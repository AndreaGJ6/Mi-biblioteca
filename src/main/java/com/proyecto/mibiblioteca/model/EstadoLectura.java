package com.proyecto.mibiblioteca.model;

/**
 * Estado de lectura de un libro. Se guarda en SQLite como texto (name()).
 */
public enum EstadoLectura {
    POR_LEER,
    LEYENDO,
    LEIDO;

    /** Convierte el texto guardado en BD a enum; si es inválido regresa POR_LEER. */
    public static EstadoLectura desdeTexto(String valor) {
        if (valor == null) return POR_LEER;
        try {
            return valueOf(valor);
        } catch (IllegalArgumentException e) {
            return POR_LEER;
        }
    }
}
