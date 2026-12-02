package com.proyecto.mibiblioteca.data.repository;

import android.database.SQLException;
import android.database.sqlite.SQLiteConstraintException;
import android.util.Log;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.remote.ErrorAppException;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.util.AppExecutors;

import java.util.concurrent.Executor;

/**
 * Base de los repositorios: ejecuta trabajo en un hilo de fondo y entrega el resultado
 * (o el error ya traducido) en el hilo principal. Ninguna excepción llega a tumbar la app.
 */
abstract class RepositorioBase {

    private static final String TAG = "Repositorio";

    /** Trabajo bloqueante (SQLite o Volley síncrono) que produce un resultado. */
    protected interface Tarea<T> {
        T ejecutar() throws Exception;
    }

    /** Permite cortar una tarea con un error de negocio (ej. libro duplicado). */
    protected static class OperacionException extends RuntimeException {
        final ErrorApp error;

        OperacionException(ErrorApp error) {
            super(error.toString());
            this.error = error;
        }
    }

    protected final AppExecutors hilos;

    protected RepositorioBase(AppExecutors hilos) {
        this.hilos = hilos;
    }

    /** Ejecuta en el hilo de base de datos. */
    protected <T> void enFondo(Tarea<T> tarea, CallbackResultado<T> callback) {
        ejecutarEn(hilos.baseDatos(), tarea, callback);
    }

    protected <T> void ejecutarEn(Executor ejecutor, Tarea<T> tarea, CallbackResultado<T> callback) {
        ejecutor.execute(() -> {
            try {
                T resultado = tarea.ejecutar();
                hilos.principal().execute(() -> callback.onExito(resultado));
            } catch (Exception e) {
                ErrorApp error = traducir(e);
                hilos.principal().execute(() -> callback.onError(error));
            }
        });
    }

    private static ErrorApp traducir(Exception e) {
        if (e instanceof OperacionException) {
            return ((OperacionException) e).error;
        }
        if (e instanceof ErrorAppException) {
            return ((ErrorAppException) e).getError();
        }
        if (e instanceof SQLiteConstraintException) {
            Log.w(TAG, "Restricción de SQLite violada", e);
            String msg = String.valueOf(e.getMessage());
            ErrorApp.Tipo tipo = msg.contains("UNIQUE") ? ErrorApp.Tipo.DUPLICADO : ErrorApp.Tipo.BASE_DATOS;
            return ErrorApp.de(tipo, msg);
        }
        if (e instanceof SQLException) {
            Log.e(TAG, "Error de SQLite", e);
            return ErrorApp.de(ErrorApp.Tipo.BASE_DATOS, e.getMessage());
        }
        Log.e(TAG, "Error inesperado", e);
        return ErrorApp.de(ErrorApp.Tipo.DESCONOCIDO, e.toString());
    }
}
