package com.proyecto.mibiblioteca.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Resultado de una búsqueda: puede venir de la red (Volley) o de la caché en SQLite.
 */
public class ResultadoBusqueda {

    private final String termino;
    private final int totalEncontrados;
    private final List<Libro> libros;
    private final boolean desdeCache;
    private final long fechaCache;          // cuándo se guardó la caché (si desdeCache)
    private final ErrorApp errorRed;        // por qué se usó la caché (null si vino de la red)

    public ResultadoBusqueda(String termino, int totalEncontrados, List<Libro> libros,
                             boolean desdeCache, long fechaCache, ErrorApp errorRed) {
        this.termino = termino;
        this.totalEncontrados = totalEncontrados;
        this.libros = libros != null ? libros : new ArrayList<>();
        this.desdeCache = desdeCache;
        this.fechaCache = fechaCache;
        this.errorRed = errorRed;
    }

    public static ResultadoBusqueda desdeRed(String termino, int total, List<Libro> libros) {
        return new ResultadoBusqueda(termino, total, libros, false, 0, null);
    }

    public static ResultadoBusqueda desdeCache(String termino, int total, List<Libro> libros,
                                               long fecha, ErrorApp motivo) {
        return new ResultadoBusqueda(termino, total, libros, true, fecha, motivo);
    }

    public String getTermino() { return termino; }
    public int getTotalEncontrados() { return totalEncontrados; }
    public List<Libro> getLibros() { return libros; }
    public boolean isDesdeCache() { return desdeCache; }
    public long getFechaCache() { return fechaCache; }
    public ErrorApp getErrorRed() { return errorRed; }
}
