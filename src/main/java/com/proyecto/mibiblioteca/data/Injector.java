package com.proyecto.mibiblioteca.data;

import android.content.Context;

import com.proyecto.mibiblioteca.data.local.BusquedaDao;
import com.proyecto.mibiblioteca.data.local.DbHelper;
import com.proyecto.mibiblioteca.data.local.LibroDao;
import com.proyecto.mibiblioteca.data.remote.OpenLibraryApi;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.data.repository.BusquedaRepository;
import com.proyecto.mibiblioteca.data.repository.LibroRepository;
import com.proyecto.mibiblioteca.data.repository.SyncRepository;
import com.proyecto.mibiblioteca.util.AppExecutors;
import com.proyecto.mibiblioteca.util.Preferencias;

/**
 * Inyección de dependencias manual (Service Locator): arma cada repositorio una sola vez
 * con sus DAOs y clientes web. Los ViewModels solo piden el repositorio que necesitan.
 */
public final class Injector {

    private static LibroRepository libroRepository;
    private static BusquedaRepository busquedaRepository;
    private static SyncRepository syncRepository;

    private Injector() {
    }

    public static synchronized LibroRepository libros(Context context) {
        if (libroRepository == null) {
            VolleyClient volley = VolleyClient.getInstance(context);
            libroRepository = new LibroRepository(
                    new LibroDao(DbHelper.getInstance(context)),
                    new OpenLibraryApi(volley), volley, AppExecutors.getInstance());
        }
        return libroRepository;
    }

    public static synchronized BusquedaRepository busquedas(Context context) {
        if (busquedaRepository == null) {
            DbHelper db = DbHelper.getInstance(context);
            VolleyClient volley = VolleyClient.getInstance(context);
            busquedaRepository = new BusquedaRepository(context,
                    new BusquedaDao(db), new LibroDao(db),
                    new OpenLibraryApi(volley), volley, AppExecutors.getInstance());
        }
        return busquedaRepository;
    }

    public static synchronized SyncRepository sync(Context context) {
        if (syncRepository == null) {
            syncRepository = new SyncRepository(
                    new LibroDao(DbHelper.getInstance(context)),
                    VolleyClient.getInstance(context),
                    new Preferencias(context), AppExecutors.getInstance());
        }
        return syncRepository;
    }
}
