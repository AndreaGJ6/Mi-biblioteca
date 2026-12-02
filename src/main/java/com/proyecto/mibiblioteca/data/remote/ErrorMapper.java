package com.proyecto.mibiblioteca.data.remote;

import com.android.volley.AuthFailureError;
import com.android.volley.NetworkError;
import com.android.volley.NoConnectionError;
import com.android.volley.ParseError;
import com.android.volley.ServerError;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.proyecto.mibiblioteca.model.ErrorApp;

/**
 * Traduce los errores de Volley a {@link ErrorApp}, para que la UI muestre un mensaje claro.
 * <pre>
 * NoConnectionError → sin Internet / servidor apagado / DNS
 * TimeoutError      → tiempo de espera agotado
 * ServerError, AuthFailureError, otros con networkResponse → respuesta HTTP no exitosa (4xx/5xx)
 * ParseError        → el JSON no es válido
 * </pre>
 */
public final class ErrorMapper {

    private ErrorMapper() {
    }

    public static ErrorApp mapear(VolleyError e) {
        String detalle = e.getClass().getSimpleName()
                + (e.getMessage() != null ? ": " + e.getMessage() : "");

        // El orden importa: NoConnectionError es subclase de NetworkError.
        if (e instanceof NoConnectionError) {
            return ErrorApp.de(ErrorApp.Tipo.SIN_CONEXION, detalle);
        }
        if (e instanceof TimeoutError) {
            return ErrorApp.de(ErrorApp.Tipo.TIEMPO_AGOTADO, detalle);
        }
        if (e instanceof ParseError) {
            return ErrorApp.de(ErrorApp.Tipo.RESPUESTA_INVALIDA, detalle);
        }
        if (e.networkResponse != null
                || e instanceof ServerError || e instanceof AuthFailureError) {
            int codigo = e.networkResponse != null ? e.networkResponse.statusCode : 0;
            if (codigo == 404) return new ErrorApp(ErrorApp.Tipo.NO_ENCONTRADO, 404, detalle);
            return ErrorApp.http(codigo, detalle);
        }
        if (e instanceof NetworkError) {
            return ErrorApp.de(ErrorApp.Tipo.SIN_CONEXION, detalle);
        }
        return ErrorApp.de(ErrorApp.Tipo.DESCONOCIDO, detalle);
    }
}
