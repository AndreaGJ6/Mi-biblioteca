package com.proyecto.mibiblioteca.data.repository;

import android.database.SQLException;
import android.util.Log;

import androidx.annotation.Nullable;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.local.LibroDao;
import com.proyecto.mibiblioteca.data.remote.OpenLibraryApi;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.model.DetalleObra;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.EstadoSync;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.util.AppExecutors;

import java.util.List;
import java.util.Map;

/**
 * Repositorio de libros: único punto de acceso a los datos para los ViewModels.
 * Decide cuándo leer/escribir en SQLite (LibroDao) y cuándo pedir datos a Open Library (Volley).
 */
public class LibroRepository extends RepositorioBase {

    private static final String TAG = "LibroRepository";

    private final LibroDao dao;
    private final OpenLibraryApi api;
    private final VolleyClient volley;

    public LibroRepository(LibroDao dao, OpenLibraryApi api, VolleyClient volley, AppExecutors hilos) {
        super(hilos);
        this.dao = dao;
        this.api = api;
        this.volley = volley;
    }

    // ---------- Lectura ----------

    public void listar(@Nullable EstadoLectura filtro, CallbackResultado<List<Libro>> callback) {
        enFondo(() -> dao.listar(filtro), callback);
    }

    public void contarPorEstado(CallbackResultado<Map<EstadoLectura, Integer>> callback) {
        enFondo(dao::contarPorEstado, callback);
    }

    public void obtener(long id, CallbackResultado<Libro> callback) {
        enFondo(() -> {
            Libro l = dao.obtenerPorId(id);
            if (l == null || l.getSyncEstado() == EstadoSync.ELIMINADO) {
                throw new OperacionException(ErrorApp.de(ErrorApp.Tipo.NO_ENCONTRADO, "id=" + id));
            }
            return l;
        }, callback);
    }

    /** Regresa el libro guardado con esa clave de Open Library, o null si no está en la biblioteca. */
    public void buscarPorOlKey(String olKey, CallbackResultado<Libro> callback) {
        enFondo(() -> {
            Libro l = dao.obtenerPorOlKey(olKey);
            return (l == null || l.getSyncEstado() == EstadoSync.ELIMINADO) ? null : l;
        }, callback);
    }

    // ---------- Escritura ----------

    /** Crea o actualiza un libro capturado en el formulario. Regresa su id. */
    public void guardar(Libro libro, CallbackResultado<Long> callback) {
        enFondo(() -> {
            if (libro.estaGuardado()) {
                if (dao.actualizar(libro) == 0) {
                    throw new OperacionException(ErrorApp.de(ErrorApp.Tipo.NO_ENCONTRADO, "id=" + libro.getId()));
                }
                return libro.getId();
            }
            return insertarOReactivar(libro);
        }, callback);
    }

    /** Agrega a la biblioteca un resultado de Open Library (integración web → local). */
    public void agregarDesdeApi(Libro resultado, CallbackResultado<Long> callback) {
        Libro nuevo = new Libro(resultado);
        nuevo.setId(0);
        nuevo.setOrigen(Libro.ORIGEN_API);
        nuevo.setEstado(EstadoLectura.POR_LEER);
        enFondo(() -> insertarOReactivar(nuevo), callback);
    }

    /**
     * Elimina un libro. Si nunca se subió al servidor se borra de inmediato; si ya existe allá
     * se marca ELIMINADO para mandar el DELETE en la próxima sincronización.
     * Regresa una copia para poder deshacer.
     */
    public void eliminar(long id, CallbackResultado<Libro> callback) {
        enFondo(() -> {
            Libro actual = dao.obtenerPorId(id);
            if (actual == null) {
                throw new OperacionException(ErrorApp.de(ErrorApp.Tipo.NO_ENCONTRADO, "id=" + id));
            }
            Libro respaldo = new Libro(actual);
            if (actual.getRemoteId() == null) dao.eliminarFisico(id);
            else dao.marcarEliminado(id);
            return respaldo;
        }, callback);
    }

    /** Deshace una eliminación con el respaldo devuelto por {@link #eliminar}. */
    public void restaurar(Libro respaldo, CallbackResultado<Void> callback) {
        enFondo(() -> {
            dao.restaurar(respaldo);
            return null;
        }, callback);
    }

    // ---------- Web ----------

    /**
     * Descarga descripción y temas (GET /works/{id}.json). Si el libro ya está guardado,
     * se cachea en SQLite para verlo después sin conexión.
     */
    public void cargarDetalleRemoto(Libro libro, Object tag, CallbackResultado<DetalleObra> callback) {
        if (!libro.esDeOpenLibrary()) {
            callback.onError(ErrorApp.de(ErrorApp.Tipo.NO_ENCONTRADO, "Libro manual sin clave de Open Library"));
            return;
        }
        api.detalleObra(libro.getOlKey(), tag, new CallbackResultado<DetalleObra>() {
            @Override
            public void onExito(DetalleObra detalle) {
                if (libro.estaGuardado()) {
                    long portadaNueva = libro.tienePortada() ? 0 : detalle.getPortadaId();
                    hilos.baseDatos().execute(() -> {
                        try {
                            dao.actualizarDetalle(libro.getId(), detalle.getDescripcion(),
                                    detalle.temasComoTexto(), portadaNueva);
                        } catch (SQLException e) {
                            Log.w(TAG, "No se pudo cachear el detalle", e);
                        }
                    });
                }
                callback.onExito(detalle);
            }

            @Override
            public void onError(ErrorApp error) {
                callback.onError(error);
            }
        });
    }

    public void cancelar(Object tag) {
        volley.cancelar(tag);
    }

    // ---------- Privados ----------

    private long insertarOReactivar(Libro libro) {
        if (libro.esDeOpenLibrary()) {
            Libro existente = dao.obtenerPorOlKey(libro.getOlKey());
            if (existente != null) {
                if (existente.getSyncEstado() != EstadoSync.ELIMINADO) {
                    throw new OperacionException(ErrorApp.de(ErrorApp.Tipo.DUPLICADO, libro.getOlKey()));
                }
                // Estaba borrado pero pendiente de DELETE: se reutiliza el registro (y su remote_id).
                libro.setId(existente.getId());
                libro.setRemoteId(existente.getRemoteId());
                libro.setCreadoEn(existente.getCreadoEn());
                dao.actualizar(libro);
                return libro.getId();
            }
        }
        return dao.insertar(libro);
    }
}
