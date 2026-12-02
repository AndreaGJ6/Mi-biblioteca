package com.proyecto.mibiblioteca.ui.formulario;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.Injector;
import com.proyecto.mibiblioteca.data.repository.LibroRepository;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.util.Evento;

/**
 * ViewModel del formulario de alta/edición (Create / Update del CRUD).
 */
public class FormularioViewModel extends AndroidViewModel {

    /** Valores capturados en pantalla (ya validados con {@link ValidadorLibro}). */
    public static class Datos {
        public String titulo;
        public String autor;
        public int anio;
        public int paginas;
        public EstadoLectura estado;
        public float calificacion;
        public String resena;
    }

    private final LibroRepository repositorio;

    private final MutableLiveData<Recurso<Libro>> original = new MutableLiveData<>();
    private final MutableLiveData<Boolean> guardando = new MutableLiveData<>(false);
    private final MutableLiveData<Evento<Long>> guardado = new MutableLiveData<>();
    private final MutableLiveData<Evento<ErrorApp>> errores = new MutableLiveData<>();

    private boolean iniciado;
    private long idEdicion;
    private boolean formularioLleno;   // evita sobrescribir lo que el usuario escribió al rotar
    private boolean hayCambios;

    public FormularioViewModel(@NonNull Application application) {
        super(application);
        repositorio = Injector.libros(application);
    }

    public LiveData<Recurso<Libro>> getOriginal() { return original; }
    public LiveData<Boolean> getGuardando() { return guardando; }
    public LiveData<Evento<Long>> getGuardado() { return guardado; }
    public LiveData<Evento<ErrorApp>> getErrores() { return errores; }

    public boolean esEdicion() { return idEdicion > 0; }
    public boolean isFormularioLleno() { return formularioLleno; }
    public void marcarFormularioLleno() { formularioLleno = true; }
    public void marcarCambios() { hayCambios = true; }
    public boolean hayCambios() { return hayCambios; }

    public void iniciar(long id) {
        if (iniciado) return;
        iniciado = true;
        idEdicion = id;
        if (!esEdicion()) {
            original.setValue(Recurso.exito(null));
            return;
        }
        original.setValue(Recurso.cargando(null));
        repositorio.obtener(id, new CallbackResultado<Libro>() {
            @Override
            public void onExito(Libro datos) {
                original.setValue(Recurso.exito(datos));
            }

            @Override
            public void onError(ErrorApp error) {
                original.setValue(Recurso.error(error, null));
            }
        });
    }

    public void guardar(Datos d) {
        if (Boolean.TRUE.equals(guardando.getValue())) return; // evita doble toque
        Libro libro;
        Recurso<Libro> o = original.getValue();
        if (esEdicion() && o != null && o.datos != null) {
            libro = new Libro(o.datos);            // conserva ol_key, portada, remote_id, etc.
        } else {
            libro = new Libro();
            libro.setOrigen(Libro.ORIGEN_MANUAL);
        }
        libro.setTitulo(d.titulo);
        libro.setAutor(d.autor);
        libro.setAnio(d.anio);
        libro.setPaginas(d.paginas);
        libro.setEstado(d.estado);
        libro.setCalificacion(d.calificacion);
        libro.setResena(d.resena);

        guardando.setValue(true);
        repositorio.guardar(libro, new CallbackResultado<Long>() {
            @Override
            public void onExito(Long id) {
                guardando.setValue(false);
                hayCambios = false;
                guardado.setValue(new Evento<>(id));
            }

            @Override
            public void onError(ErrorApp error) {
                guardando.setValue(false);
                errores.setValue(new Evento<>(error));
            }
        });
    }
}
