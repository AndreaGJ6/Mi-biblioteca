package com.proyecto.mibiblioteca.data.repository;

import android.content.Context;
import android.database.SQLException;
import android.util.Log;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.local.BusquedaDao;
import com.proyecto.mibiblioteca.data.local.LibroDao;
import com.proyecto.mibiblioteca.data.remote.JsonMapper;
import com.proyecto.mibiblioteca.data.remote.OpenLibraryApi;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.ResultadoBusqueda;
import com.proyecto.mibiblioteca.util.AppExecutors;
import com.proyecto.mibiblioteca.util.NetworkUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Búsqueda con estrategia "red primero, caché como respaldo":
 * <ol>
 *   <li>Sin red → se leen los resultados guardados en SQLite.</li>
 *   <li>Con red → GET a Open Library con Volley; si responde, se guardan en SQLite (caché + historial).</li>
 *   <li>Si la petición falla (timeout, HTTP 5xx, JSON inválido) → se intenta la caché.</li>
 *   <li>Si tampoco hay caché → se entrega el error para que la UI lo muestre con "Reintentar".</li>
 * </ol>
 */
public class BusquedaRepository extends RepositorioBase {

    private static final String TAG = "BusquedaRepository";

    private final Context appContext;
    private final BusquedaDao busquedaDao;
    private final LibroDao libroDao;
    private final OpenLibraryApi api;
    private final VolleyClient volley;

    public BusquedaRepository(Context context, BusquedaDao busquedaDao, LibroDao libroDao,
                              OpenLibraryApi api, VolleyClient volley, AppExecutors hilos) {
        super(hilos);
        this.appContext = context.getApplicationContext();
        this.busquedaDao = busquedaDao;
        this.libroDao = libroDao;
        this.api = api;
        this.volley = volley;
    }

    public void buscar(String termino, Object tag, CallbackResultado<ResultadoBusqueda> callback) {
        if (!NetworkUtils.hayConexion(appContext)) {
            usarCache(termino, ErrorApp.de(ErrorApp.Tipo.SIN_CONEXION, "Sin red activa"), callback);
            return;
        }
        api.buscar(termino, tag, new CallbackResultado<JsonMapper.BusquedaRemota>() {
            @Override
            public void onExito(JsonMapper.BusquedaRemota remota) {
                enFondo(() -> {
                    try {
                        busquedaDao.guardar(termino, remota.total, remota.libros);
                    } catch (SQLException e) {
                        // La caché es opcional: si falla, los resultados se muestran igual.
                        Log.w(TAG, "No se pudo guardar la caché de la búsqueda", e);
                    }
                    marcarExistentes(remota.libros);
                    return ResultadoBusqueda.desdeRed(termino, remota.total, remota.libros);
                }, callback);
            }

            @Override
            public void onError(ErrorApp error) {
                usarCache(termino, error, callback);
            }
        });
    }

    /** Recalcula qué resultados ya están en la biblioteca (al volver del detalle). */
    public void actualizarMarcas(List<Libro> actuales, CallbackResultado<List<Libro>> callback) {
        List<Libro> copia = new ArrayList<>();
        for (Libro l : actuales) copia.add(new Libro(l));
        enFondo(() -> {
            marcarExistentes(copia);
            return copia;
        }, callback);
    }

    public void recientes(CallbackResultado<List<String>> callback) {
        enFondo(() -> busquedaDao.recientes(BusquedaDao.MAX_HISTORIAL), callback);
    }

    public void borrarHistorial(CallbackResultado<Void> callback) {
        enFondo(() -> {
            busquedaDao.borrarHistorial();
            return null;
        }, callback);
    }

    public void cancelar(Object tag) {
        volley.cancelar(tag);
    }

    private void usarCache(String termino, ErrorApp motivo, CallbackResultado<ResultadoBusqueda> callback) {
        enFondo(() -> {
            BusquedaDao.Cache cache = busquedaDao.obtenerCache(termino);
            if (cache == null) {
                throw new OperacionException(motivo); // no hay respaldo: se muestra el error original
            }
            marcarExistentes(cache.libros);
            return ResultadoBusqueda.desdeCache(termino, cache.total, cache.libros, cache.fecha, motivo);
        }, callback);
    }

    private void marcarExistentes(List<Libro> libros) {
        List<String> claves = new ArrayList<>();
        for (Libro l : libros) claves.add(l.getOlKey());
        Set<String> existentes = libroDao.olKeysExistentes(claves);
        for (Libro l : libros) l.setEnBiblioteca(existentes.contains(l.getOlKey()));
    }
}
