package com.proyecto.mibiblioteca.ui.main;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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

import java.util.List;
import java.util.Map;

/**
 * ViewModel de "Mi biblioteca". Sobrevive a la rotación, así que la lista y el filtro
 * no se pierden ni se vuelven a consultar innecesariamente.
 */
public class BibliotecaViewModel extends AndroidViewModel {

    private final LibroRepository repositorio;

    private final MutableLiveData<Recurso<List<Libro>>> libros = new MutableLiveData<>();
    private final MutableLiveData<Map<EstadoLectura, Integer>> conteos = new MutableLiveData<>();
    private final MutableLiveData<Evento<Libro>> libroEliminado = new MutableLiveData<>();
    private final MutableLiveData<Evento<ErrorApp>> errores = new MutableLiveData<>();

    @Nullable
    private EstadoLectura filtro;          // null = todos
    private int solicitudActual;            // descarta respuestas viejas si cambian rápido de filtro

    public BibliotecaViewModel(@NonNull Application application) {
        super(application);
        repositorio = Injector.libros(application);
    }

    public LiveData<Recurso<List<Libro>>> getLibros() { return libros; }
    public LiveData<Map<EstadoLectura, Integer>> getConteos() { return conteos; }
    public LiveData<Evento<Libro>> getLibroEliminado() { return libroEliminado; }
    public LiveData<Evento<ErrorApp>> getErrores() { return errores; }

    @Nullable
    public EstadoLectura getFiltro() { return filtro; }

    public void setFiltro(@Nullable EstadoLectura nuevo) {
        if (nuevo == filtro) return;
        filtro = nuevo;
        cargar();
    }

    /** Lee la lista (filtrada) y los conteos desde SQLite. */
    public void cargar() {
        final int id = ++solicitudActual;
        final List<Libro> previos = libros.getValue() != null ? libros.getValue().datos : null;
        libros.setValue(Recurso.cargando(previos));

        repositorio.listar(filtro, new CallbackResultado<List<Libro>>() {
            @Override
            public void onExito(List<Libro> datos) {
                if (id == solicitudActual) libros.setValue(Recurso.exito(datos));
            }

            @Override
            public void onError(ErrorApp error) {
                if (id == solicitudActual) libros.setValue(Recurso.error(error, previos));
            }
        });

        repositorio.contarPorEstado(new CallbackResultado<Map<EstadoLectura, Integer>>() {
            @Override
            public void onExito(Map<EstadoLectura, Integer> datos) {
                conteos.setValue(datos);
            }

            @Override
            public void onError(ErrorApp error) {
                // Los conteos son informativos; el error principal se muestra con la lista.
            }
        });
    }

    public void eliminar(Libro libro) {
        repositorio.eliminar(libro.getId(), new CallbackResultado<Libro>() {
            @Override
            public void onExito(Libro respaldo) {
                libroEliminado.setValue(new Evento<>(respaldo));
                cargar();
            }

            @Override
            public void onError(ErrorApp error) {
                errores.setValue(new Evento<>(error));
                cargar(); // regresa el elemento deslizado a la lista
            }
        });
    }

    public void deshacerEliminacion(Libro respaldo) {
        repositorio.restaurar(respaldo, new CallbackResultado<Void>() {
            @Override
            public void onExito(Void datos) {
                cargar();
            }

            @Override
            public void onError(ErrorApp error) {
                errores.setValue(new Evento<>(error));
            }
        });
    }
}
