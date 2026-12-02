package com.proyecto.mibiblioteca.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Datos extra de una obra que se obtienen de GET /works/{id}.json en Open Library.
 */
public class DetalleObra {

    private final String descripcion;
    private final List<String> temas;
    private final long portadaId;

    public DetalleObra(String descripcion, List<String> temas, long portadaId) {
        this.descripcion = descripcion;
        this.temas = temas != null ? temas : new ArrayList<>();
        this.portadaId = portadaId;
    }

    public String getDescripcion() { return descripcion; }

    public List<String> getTemas() { return temas; }

    public long getPortadaId() { return portadaId; }

    /** Temas unidos por coma para guardarlos en una sola columna TEXT. */
    public String temasComoTexto() {
        return String.join(", ", temas);
    }
}
