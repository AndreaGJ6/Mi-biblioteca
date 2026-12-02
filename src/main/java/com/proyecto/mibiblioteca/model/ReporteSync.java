package com.proyecto.mibiblioteca.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resultado de una sincronización: una línea por petición HTTP realizada.
 * Sirve como evidencia en pantalla de la comunicación con el servicio web.
 */
public class ReporteSync {

    /** Una petición HTTP ejecutada durante la sincronización. */
    public static class Entrada {
        public final String metodo;     // GET, POST, PUT, DELETE
        public final String ruta;       // ej. /libros/3
        public final int codigoHttp;    // 0 si no hubo respuesta
        public final boolean exito;
        public final String detalle;    // título del libro o mensaje de error

        public Entrada(String metodo, String ruta, int codigoHttp, boolean exito, String detalle) {
            this.metodo = metodo;
            this.ruta = ruta;
            this.codigoHttp = codigoHttp;
            this.exito = exito;
            this.detalle = detalle;
        }
    }

    private final boolean restauracion;   // true = GET /libros, false = subir cambios
    private final List<Entrada> entradas = new ArrayList<>();
    private int insertadosLocal;
    private int actualizadosLocal;
    private int omitidos;
    private ErrorApp errorFatal;      // si se abortó (ej. servidor apagado)

    public ReporteSync(boolean restauracion) {
        this.restauracion = restauracion;
    }

    public boolean esRestauracion() { return restauracion; }

    public void agregar(Entrada e) { entradas.add(e); }

    public List<Entrada> getEntradas() { return Collections.unmodifiableList(entradas); }

    public int getExitos() {
        int n = 0;
        for (Entrada e : entradas) if (e.exito) n++;
        return n;
    }

    public int getFallos() { return entradas.size() - getExitos(); }

    public void sumarInsertadoLocal() { insertadosLocal++; }
    public void sumarActualizadoLocal() { actualizadosLocal++; }
    public void sumarOmitido() { omitidos++; }

    public int getInsertadosLocal() { return insertadosLocal; }
    public int getActualizadosLocal() { return actualizadosLocal; }
    public int getOmitidos() { return omitidos; }

    public ErrorApp getErrorFatal() { return errorFatal; }
    public void setErrorFatal(ErrorApp errorFatal) { this.errorFatal = errorFatal; }
}
