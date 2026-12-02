package com.proyecto.mibiblioteca.util;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hilos de la app:
 * <ul>
 *   <li>baseDatos(): un solo hilo para SQLite → nunca se bloquea la UI y las escrituras no compiten.</li>
 *   <li>sincronizacion(): hilo para la sincronización (peticiones Volley síncronas + SQLite).</li>
 *   <li>principal(): regresa resultados al hilo de UI.</li>
 * </ul>
 */
public final class AppExecutors {

    private static volatile AppExecutors instancia;

    private final ExecutorService baseDatos =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "mibiblioteca-bd"));
    private final ExecutorService sincronizacion =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "mibiblioteca-sync"));
    private final Executor principal = new EjecutorPrincipal();

    public static AppExecutors getInstance() {
        if (instancia == null) {
            synchronized (AppExecutors.class) {
                if (instancia == null) instancia = new AppExecutors();
            }
        }
        return instancia;
    }

    private AppExecutors() {
    }

    public Executor baseDatos() {
        return baseDatos;
    }

    public Executor sincronizacion() {
        return sincronizacion;
    }

    public Executor principal() {
        return principal;
    }

    private static class EjecutorPrincipal implements Executor {
        private final Handler handler = new Handler(Looper.getMainLooper());

        @Override
        public void execute(@NonNull Runnable comando) {
            handler.post(comando);
        }
    }
}
