package com.proyecto.mibiblioteca.model;

/**
 * Envoltura del estado de una carga para la UI: CARGANDO, EXITO o ERROR.
 * Así cada pantalla puede mostrar indicador de progreso, contenido o mensaje de error.
 */
public final class Recurso<T> {

    public enum Estado { CARGANDO, EXITO, ERROR }

    public final Estado estado;
    public final T datos;
    public final ErrorApp error;

    private Recurso(Estado estado, T datos, ErrorApp error) {
        this.estado = estado;
        this.datos = datos;
        this.error = error;
    }

    public static <T> Recurso<T> cargando(T datosPrevios) {
        return new Recurso<>(Estado.CARGANDO, datosPrevios, null);
    }

    public static <T> Recurso<T> exito(T datos) {
        return new Recurso<>(Estado.EXITO, datos, null);
    }

    public static <T> Recurso<T> error(ErrorApp error, T datosPrevios) {
        return new Recurso<>(Estado.ERROR, datosPrevios, error);
    }
}
