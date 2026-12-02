package com.proyecto.mibiblioteca.ui.detalle;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.Injector;
import com.proyecto.mibiblioteca.data.repository.LibroRepository;
import com.proyecto.mibiblioteca.model.DetalleObra;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.util.Evento;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Detalle de un libro. Funciona en dos modos:
 * <ul>
 *   <li>Local: el libro está en SQLite (se puede editar/eliminar).</li>
 *   <li>Remoto: es un resultado de Open Library (se puede agregar a la biblioteca).</li>
 * </ul>
 * La descripción se toma de SQLite si ya está guardada; si no, se descarga con Volley
 * (GET /works/{id}.json) y se guarda en SQLite para la próxima vez.
 */
public class DetalleViewModel extends AndroidViewModel {

    private final LibroRepository repositorio;
    private final Object tagVolley = new Object();

    private final MutableLiveData<Recurso<Libro>> libro = new MutableLiveData<>();
    private final MutableLiveData<Recurso<DetalleObra>> detalle = new MutableLiveData<>();
    private final MutableLiveData<Boolean> guardando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Integer>> mensajes = new MutableLiveData<>();
    private final MutableLiveData<Evento<ErrorApp>> errores = new MutableLiveData<>();
    private final MutableLiveData<Evento<Boolean>> cerrar = new MutableLiveData<>();

    private boolean iniciado;
    private long idLocal;              // > 0 cuando el libro está en la biblioteca

    public DetalleViewModel(@NonNull Application application) {
        super(application);
        repositorio = Injector.libros(application);
    }

    public LiveData<Recurso<Libro>> getLibro() { return libro; }
    public LiveData<Recurso<DetalleObra>> getDetalle() { return detalle; }
    public LiveData<Boolean> getGuardando() { return guardando; }
    public LiveData<Evento<Integer>> getMensajes() { return mensajes; }
    public LiveData<Evento<ErrorApp>> getErrores() { return errores; }
    public LiveData<Evento<Boolean>> getCerrar() { return cerrar; }

    public boolean esLocal() { return idLocal > 0; }
    public long getIdLocal() { return idLocal; }

    // ---------- Inicio (solo una vez; al rotar el ViewModel ya tiene los datos) ----------

    public void iniciarLocal(long id) {
        if (iniciado) return;
        iniciado = true;
        idLocal = id;
        cargarLocal(true);
    }

    public void iniciarResultado(Libro resultado) {
        if (iniciado) return;
        iniciado = true;
        libro.setValue(Recurso.exito(resultado));
        // ¿Ya está guardado? Entonces se muestra la versión local (con estado, reseña, etc.).
        repositorio.buscarPorOlKey(resultado.getOlKey(), new CallbackResultado<Libro>() {
            @Override
            public void onExito(Libro local) {
                if (local != null) {
                    idLocal = local.getId();
                    libro.setValue(Recurso.exito(local));
                    resolverDetalle(local);
                } else {
                    descargarDetalle(resultado);
                }
            }

            @Override
            public void onError(ErrorApp error) {
                descargarDetalle(resultado);
            }
        });
    }

    /** Al volver del formulario se recarga desde SQLite para mostrar los cambios. */
    public void recargarSiEsLocal() {
        if (esLocal()) cargarLocal(false);
    }

    private void cargarLocal(boolean conDetalle) {
        Libro previo = libro.getValue() != null ? libro.getValue().datos : null;
        if (previo == null) libro.setValue(Recurso.cargando(null));
        repositorio.obtener(idLocal, new CallbackResultado<Libro>() {
            @Override
            public void onExito(Libro datos) {
                libro.setValue(Recurso.exito(datos));
                if (conDetalle) resolverDetalle(datos);
            }

            @Override
            public void onError(ErrorApp error) {
                libro.setValue(Recurso.error(error, previo));
            }
        });
    }

    // ---------- Descripción: SQLite primero, Volley si falta ----------

    private void resolverDetalle(Libro l) {
        boolean tieneDescripcion = l.getDescripcion() != null && !l.getDescripcion().isEmpty();
        if (tieneDescripcion || !l.esDeOpenLibrary()) {
            detalle.setValue(Recurso.exito(new DetalleObra(l.getDescripcion(), temasDe(l), 0)));
        } else {
            descargarDetalle(l);
        }
    }

    private void descargarDetalle(Libro l) {
        if (!l.esDeOpenLibrary()) {
            detalle.setValue(Recurso.exito(new DetalleObra(l.getDescripcion(), temasDe(l), 0)));
            return;
        }
        detalle.setValue(Recurso.cargando(null));
        repositorio.cargarDetalleRemoto(l, tagVolley, new CallbackResultado<DetalleObra>() {
            @Override
            public void onExito(DetalleObra datos) {
                detalle.setValue(Recurso.exito(datos));
            }

            @Override
            public void onError(ErrorApp error) {
                detalle.setValue(Recurso.error(error, null));
            }
        });
    }

    public void reintentarDetalle() {
        Recurso<Libro> actual = libro.getValue();
        if (actual != null && actual.datos != null) descargarDetalle(actual.datos);
    }

    // ---------- Acciones ----------

    /** Guarda el resultado de Open Library en SQLite junto con la descripción ya descargada. */
    public void agregarABiblioteca() {
        Recurso<Libro> actual = libro.getValue();
        if (actual == null || actual.datos == null || esLocal()) return;
        Libro nuevo = new Libro(actual.datos);
        Recurso<DetalleObra> d = detalle.getValue();
        if (d != null && d.estado == Recurso.Estado.EXITO && d.datos != null) {
            nuevo.setDescripcion(d.datos.getDescripcion());
            nuevo.setTemas(d.datos.temasComoTexto());
            if (!nuevo.tienePortada()) nuevo.setPortadaId(d.datos.getPortadaId());
        }
        guardando.setValue(true);
        repositorio.agregarDesdeApi(nuevo, new CallbackResultado<Long>() {
            @Override
            public void onExito(Long id) {
                guardando.setValue(false);
                idLocal = id;
                mensajes.setValue(new Evento<>(R.string.agregado_biblioteca));
                cargarLocal(false);
            }

            @Override
            public void onError(ErrorApp error) {
                guardando.setValue(false);
                errores.setValue(new Evento<>(error));
            }
        });
    }

    public void eliminar() {
        if (!esLocal()) return;
        guardando.setValue(true);
        repositorio.eliminar(idLocal, new CallbackResultado<Libro>() {
            @Override
            public void onExito(Libro respaldo) {
                guardando.setValue(false);
                cerrar.setValue(new Evento<>(true));
            }

            @Override
            public void onError(ErrorApp error) {
                guardando.setValue(false);
                errores.setValue(new Evento<>(error));
            }
        });
    }

    @StringRes
    public int textoSync(Libro l) {
        switch (l.getSyncEstado()) {
            case SINCRONIZADO: return R.string.sync_ok;
            default: return R.string.sync_pendiente;
        }
    }

    private static List<String> temasDe(Libro l) {
        if (l.getTemas() == null || l.getTemas().trim().isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(l.getTemas().split("\\s*,\\s*")));
    }

    @Override
    protected void onCleared() {
        repositorio.cancelar(tagVolley);
    }
}
