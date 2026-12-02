package com.proyecto.mibiblioteca.data.repository;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.local.LibroDao;
import com.proyecto.mibiblioteca.data.remote.ErrorAppException;
import com.proyecto.mibiblioteca.data.remote.JsonMapper;
import com.proyecto.mibiblioteca.data.remote.SyncApi;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.EstadoSync;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.ReporteSync;
import com.proyecto.mibiblioteca.model.ResumenSync;
import com.proyecto.mibiblioteca.util.AppExecutors;
import com.proyecto.mibiblioteca.util.Preferencias;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

/**
 * Sincronización "offline first": SQLite es la fuente de verdad y el servidor es un respaldo.
 * <pre>
 * SUBIR CAMBIOS (por cada registro pendiente):
 *   PENDIENTE sin remote_id  → POST   /libros        → guarda el id que asigna el servidor
 *   PENDIENTE con remote_id  → PUT    /libros/{id}   (si responde 404 se vuelve a crear con POST)
 *   ELIMINADO con remote_id  → DELETE /libros/{id}   → se borra físicamente en SQLite
 *
 * RESTAURAR (GET /libros):
 *   no existe local          → INSERT (SINCRONIZADO)
 *   existe y SINCRONIZADO    → UPDATE con los datos del servidor
 *   existe con cambios       → se conserva la versión local (se subirá después)
 * </pre>
 */
public class SyncRepository extends RepositorioBase {

    private final LibroDao dao;
    private final VolleyClient volley;
    private final Preferencias preferencias;

    public SyncRepository(LibroDao dao, VolleyClient volley, Preferencias preferencias, AppExecutors hilos) {
        super(hilos);
        this.dao = dao;
        this.volley = volley;
        this.preferencias = preferencias;
    }

    public void resumen(CallbackResultado<ResumenSync> callback) {
        enFondo(dao::resumenSync, callback);
    }

    public String getUrlServidor() {
        return preferencias.getUrlSync();
    }

    public long getUltimaSync() {
        return preferencias.getUltimaSync();
    }

    // ===================== Subir cambios =====================

    public void subirCambios(String urlBase, CallbackResultado<ReporteSync> callback) {
        preferencias.setUrlSync(urlBase);
        ejecutarEn(hilos.sincronizacion(), () -> {
            SyncApi api = new SyncApi(volley, urlBase);
            ReporteSync reporte = new ReporteSync(false);
            List<Libro> pendientes = dao.listarPendientesSync();

            for (Libro libro : pendientes) {
                try {
                    if (libro.getSyncEstado() == EstadoSync.ELIMINADO) {
                        borrarRemoto(api, libro, reporte);
                    } else if (libro.getRemoteId() == null) {
                        crearRemoto(api, libro, reporte);
                    } else {
                        actualizarRemoto(api, libro, reporte);
                    }
                } catch (ErrorAppException e) {
                    // Si el servidor no responde no tiene caso seguir: se aborta y se conservan pendientes.
                    if (e.getError().esFallaDeConexion()) {
                        reporte.setErrorFatal(e.getError());
                        break;
                    }
                    // Otros errores (ej. HTTP 500 en un registro) no detienen a los demás.
                }
            }
            if (reporte.getErrorFatal() == null) {
                preferencias.setUltimaSync(System.currentTimeMillis());
            }
            return reporte;
        }, callback);
    }

    private void crearRemoto(SyncApi api, Libro libro, ReporteSync reporte) throws ErrorAppException {
        String ruta = api.ruta(null);
        try {
            SyncApi.Respuesta<String> r = api.crear(aJson(libro));
            dao.guardarRemoteId(libro.getId(), r.cuerpo);
            dao.marcarSincronizado(libro.getId(), libro.getActualizadoEn());
            reporte.agregar(new ReporteSync.Entrada("POST", ruta, r.codigoHttp, true,
                    libro.getTitulo() + " → id " + r.cuerpo));
        } catch (ErrorAppException e) {
            reporte.agregar(fallo("POST", ruta, libro, e.getError()));
            throw e;
        }
    }

    private void actualizarRemoto(SyncApi api, Libro libro, ReporteSync reporte) throws ErrorAppException {
        String ruta = api.ruta(libro.getRemoteId());
        try {
            SyncApi.Respuesta<JSONObject> r = api.actualizar(libro.getRemoteId(), aJson(libro));
            dao.marcarSincronizado(libro.getId(), libro.getActualizadoEn());
            reporte.agregar(new ReporteSync.Entrada("PUT", ruta, r.codigoHttp, true, libro.getTitulo()));
        } catch (ErrorAppException e) {
            if (e.getError().getTipo() == ErrorApp.Tipo.NO_ENCONTRADO) {
                // El servidor ya no lo tiene (ej. se borró db.json): se vuelve a crear con POST.
                reporte.agregar(new ReporteSync.Entrada("PUT", ruta, 404, true,
                        libro.getTitulo() + " (no existía en el servidor, se crea de nuevo)"));
                crearRemoto(api, libro, reporte);
                return;
            }
            reporte.agregar(fallo("PUT", ruta, libro, e.getError()));
            throw e;
        }
    }

    private void borrarRemoto(SyncApi api, Libro libro, ReporteSync reporte) throws ErrorAppException {
        if (libro.getRemoteId() == null) {           // nunca se subió: basta con borrarlo local
            dao.eliminarFisico(libro.getId());
            return;
        }
        String ruta = api.ruta(libro.getRemoteId());
        try {
            SyncApi.Respuesta<String> r = api.eliminar(libro.getRemoteId());
            dao.eliminarFisico(libro.getId());
            reporte.agregar(new ReporteSync.Entrada("DELETE", ruta, r.codigoHttp, true, libro.getTitulo()));
        } catch (ErrorAppException e) {
            if (e.getError().getTipo() == ErrorApp.Tipo.NO_ENCONTRADO) {
                // Ya no existía en el servidor: el objetivo se cumplió igualmente.
                dao.eliminarFisico(libro.getId());
                reporte.agregar(new ReporteSync.Entrada("DELETE", ruta, 404, true,
                        libro.getTitulo() + " (ya no existía)"));
                return;
            }
            reporte.agregar(fallo("DELETE", ruta, libro, e.getError()));
            throw e;
        }
    }

    // ===================== Restaurar =====================

    public void restaurar(String urlBase, CallbackResultado<ReporteSync> callback) {
        preferencias.setUrlSync(urlBase);
        ejecutarEn(hilos.sincronizacion(), () -> {
            SyncApi api = new SyncApi(volley, urlBase);
            ReporteSync reporte = new ReporteSync(true);
            JSONArray registros;
            try {
                SyncApi.Respuesta<JSONArray> r = api.listar();
                registros = r.cuerpo;
                reporte.agregar(new ReporteSync.Entrada("GET", api.ruta(null), r.codigoHttp, true,
                        registros.length() + " registros recibidos"));
            } catch (ErrorAppException e) {
                reporte.agregar(new ReporteSync.Entrada("GET", api.ruta(null),
                        e.getError().getCodigoHttp(), false, e.getError().getTipo().name()));
                reporte.setErrorFatal(e.getError());
                return reporte;
            }

            // Todo en una transacción: si algo falla no queda la base a medias.
            dao.enTransaccion(() -> {
                for (int i = 0; i < registros.length(); i++) {
                    Libro remoto = JsonMapper.jsonALibro(registros.optJSONObject(i));
                    if (remoto == null) {
                        reporte.sumarOmitido();
                        continue;
                    }
                    combinar(remoto, reporte);
                }
            });
            preferencias.setUltimaSync(System.currentTimeMillis());
            return reporte;
        }, callback);
    }

    private void combinar(Libro remoto, ReporteSync reporte) {
        Libro local = dao.obtenerPorRemoteId(remoto.getRemoteId());

        if (local == null && remoto.esDeOpenLibrary()) {
            Libro mismoLibro = dao.obtenerPorOlKey(remoto.getOlKey());
            if (mismoLibro != null) {
                if (mismoLibro.getRemoteId() == null) {
                    // Ya existe localmente sin subir: se enlaza para que la próxima vez sea PUT y no POST.
                    dao.guardarRemoteId(mismoLibro.getId(), remoto.getRemoteId());
                }
                reporte.sumarOmitido();
                return;
            }
        }

        if (local == null) {
            dao.insertarDesdeServidor(remoto);
            reporte.sumarInsertadoLocal();
        } else if (local.getSyncEstado() == EstadoSync.SINCRONIZADO) {
            dao.actualizarDesdeServidor(local.getId(), remoto);
            reporte.sumarActualizadoLocal();
        } else {
            reporte.sumarOmitido(); // tiene cambios locales pendientes: gana la versión local
        }
    }

    public void cancelar() {
        volley.cancelar(SyncApi.TAG);
    }

    // ===================== Utilidades =====================

    private static JSONObject aJson(Libro libro) throws ErrorAppException {
        try {
            return JsonMapper.libroAJson(libro);
        } catch (JSONException e) {
            throw new ErrorAppException(ErrorApp.de(ErrorApp.Tipo.DESCONOCIDO, e.getMessage()));
        }
    }

    private static ReporteSync.Entrada fallo(String metodo, String ruta, Libro libro, ErrorApp error) {
        return new ReporteSync.Entrada(metodo, ruta, error.getCodigoHttp(), false,
                libro.getTitulo() + " · " + error.getTipo().name());
    }
}
