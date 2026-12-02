package com.proyecto.mibiblioteca.ui.buscar;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.Injector;
import com.proyecto.mibiblioteca.data.repository.BusquedaRepository;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.model.ResultadoBusqueda;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel de la búsqueda en Open Library. Conserva los resultados al rotar la pantalla
 * (no se repite la petición HTTP) y cancela las peticiones de Volley al cerrarse.
 */
public class BuscarViewModel extends AndroidViewModel {

    public static final int MIN_CARACTERES = 2;

    private final BusquedaRepository repositorio;
    /** Etiqueta única de esta pantalla para cancelar sus peticiones en Volley. */
    private final Object tagVolley = new Object();

    private final MutableLiveData<Recurso<ResultadoBusqueda>> resultado = new MutableLiveData<>();
    private final MutableLiveData<List<String>> recientes = new MutableLiveData<>();

    private String ultimoTermino;
    private int solicitudActual;

    public BuscarViewModel(@NonNull Application application) {
        super(application);
        repositorio = Injector.busquedas(application);
        cargarRecientes();
    }

    public LiveData<Recurso<ResultadoBusqueda>> getResultado() { return resultado; }
    public LiveData<List<String>> getRecientes() { return recientes; }
    public String getUltimoTermino() { return ultimoTermino; }

    public static String normalizar(String texto) {
        return texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
    }

    public void buscar(String texto) {
        String termino = normalizar(texto);
        if (termino.length() < MIN_CARACTERES) return;

        ultimoTermino = termino;
        final int id = ++solicitudActual;
        repositorio.cancelar(tagVolley);           // si había una búsqueda anterior en curso
        resultado.setValue(Recurso.cargando(null));

        repositorio.buscar(termino, tagVolley, new CallbackResultado<ResultadoBusqueda>() {
            @Override
            public void onExito(ResultadoBusqueda datos) {
                if (id != solicitudActual) return;   // respuesta vieja: se ignora
                resultado.setValue(Recurso.exito(datos));
                cargarRecientes();
            }

            @Override
            public void onError(ErrorApp error) {
                if (id != solicitudActual) return;
                resultado.setValue(Recurso.error(error, null));
            }
        });
    }

    public void reintentar() {
        if (ultimoTermino != null) buscar(ultimoTermino);
    }

    /** Al volver del detalle actualiza la marca "En tu biblioteca" sin repetir la búsqueda. */
    public void refrescarMarcas() {
        Recurso<ResultadoBusqueda> actual = resultado.getValue();
        if (actual == null || actual.estado != Recurso.Estado.EXITO || actual.datos == null) return;
        ResultadoBusqueda r = actual.datos;
        final int id = solicitudActual;
        repositorio.actualizarMarcas(r.getLibros(), new CallbackResultado<List<Libro>>() {
            @Override
            public void onExito(List<Libro> libros) {
                if (id != solicitudActual) return;
                resultado.setValue(Recurso.exito(new ResultadoBusqueda(r.getTermino(),
                        r.getTotalEncontrados(), libros, r.isDesdeCache(), r.getFechaCache(), r.getErrorRed())));
            }

            @Override
            public void onError(ErrorApp error) {
                // No es crítico: se conserva la lista actual.
            }
        });
    }

    public final void cargarRecientes() {
        repositorio.recientes(new CallbackResultado<List<String>>() {
            @Override
            public void onExito(List<String> datos) {
                recientes.setValue(datos);
            }

            @Override
            public void onError(ErrorApp error) {
                recientes.setValue(new ArrayList<>());
            }
        });
    }

    public void borrarHistorial() {
        repositorio.borrarHistorial(new CallbackResultado<Void>() {
            @Override
            public void onExito(Void datos) {
                recientes.setValue(new ArrayList<>());
            }

            @Override
            public void onError(ErrorApp error) {
                cargarRecientes();
            }
        });
    }

    @Override
    protected void onCleared() {
        // La pantalla se cerró definitivamente: se cancelan peticiones para no gastar datos.
        repositorio.cancelar(tagVolley);
    }
}
