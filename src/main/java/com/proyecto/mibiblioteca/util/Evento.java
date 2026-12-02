package com.proyecto.mibiblioteca.util;

import androidx.annotation.Nullable;

/**
 * Envoltura para eventos de una sola vez (Snackbar, cerrar pantalla) enviados por LiveData.
 * Evita que el mensaje se repita al rotar la pantalla, porque LiveData reenvía su último valor.
 */
public class Evento<T> {

    private final T contenido;
    private boolean manejado;

    public Evento(T contenido) {
        this.contenido = contenido;
    }

    /** Devuelve el contenido solo la primera vez; después regresa null. */
    @Nullable
    public T obtenerSiNoManejado() {
        if (manejado) return null;
        manejado = true;
        return contenido;
    }
}
