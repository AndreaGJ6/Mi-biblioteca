package com.proyecto.mibiblioteca.model;

/**
 * Conteo de registros por estado de sincronización (consulta GROUP BY en SQLite).
 */
public class ResumenSync {

    public final int pendientes;
    public final int eliminados;
    public final int sincronizados;

    public ResumenSync(int pendientes, int eliminados, int sincronizados) {
        this.pendientes = pendientes;
        this.eliminados = eliminados;
        this.sincronizados = sincronizados;
    }

    public int totalPorSubir() {
        return pendientes + eliminados;
    }
}
