package com.proyecto.mibiblioteca.model;

/**
 * Error de la aplicación independiente de Android (no usa Context).
 * La capa de UI lo traduce a un texto de strings.xml con {@code MensajesError}.
 */
public class ErrorApp {

    public enum Tipo {
        SIN_CONEXION,
        TIEMPO_AGOTADO,
        HTTP,
        RESPUESTA_INVALIDA,
        BASE_DATOS,
        DUPLICADO,
        NO_ENCONTRADO,
        DESCONOCIDO
    }

    private final Tipo tipo;
    private final int codigoHttp;   // solo si tipo == HTTP
    private final String detalle;   // mensaje técnico (para Logcat)

    public ErrorApp(Tipo tipo, int codigoHttp, String detalle) {
        this.tipo = tipo;
        this.codigoHttp = codigoHttp;
        this.detalle = detalle;
    }

    public static ErrorApp de(Tipo tipo, String detalle) {
        return new ErrorApp(tipo, 0, detalle);
    }

    public static ErrorApp http(int codigo, String detalle) {
        return new ErrorApp(Tipo.HTTP, codigo, detalle);
    }

    public Tipo getTipo() { return tipo; }
    public int getCodigoHttp() { return codigoHttp; }
    public String getDetalle() { return detalle; }

    /** Errores en los que no tiene sentido seguir mandando más peticiones al mismo servidor. */
    public boolean esFallaDeConexion() {
        return tipo == Tipo.SIN_CONEXION || tipo == Tipo.TIEMPO_AGOTADO;
    }

    @Override
    public String toString() {
        return tipo + (codigoHttp > 0 ? " (HTTP " + codigoHttp + ")" : "")
                + (detalle != null ? ": " + detalle : "");
    }
}
