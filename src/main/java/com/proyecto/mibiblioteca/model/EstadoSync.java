package com.proyecto.mibiblioteca.model;

/**
 * Estado de sincronización de un registro local respecto al servidor.
 * <ul>
 *   <li>PENDIENTE: creado o modificado localmente, falta subirlo (POST o PUT).</li>
 *   <li>SINCRONIZADO: igual que en el servidor.</li>
 *   <li>ELIMINADO: borrado localmente (oculto en la UI), falta el DELETE en el servidor.</li>
 * </ul>
 */
public enum EstadoSync {
    PENDIENTE,
    SINCRONIZADO,
    ELIMINADO;

    public static EstadoSync desdeTexto(String valor) {
        if (valor == null) return PENDIENTE;
        try {
            return valueOf(valor);
        } catch (IllegalArgumentException e) {
            return PENDIENTE;
        }
    }
}
