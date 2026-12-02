package com.proyecto.mibiblioteca.ui.common;

import android.content.Context;

import androidx.annotation.DrawableRes;

import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.ErrorApp;

/**
 * Traduce un {@link ErrorApp} a textos e íconos de recursos (strings.xml / drawable).
 */
public final class MensajesError {

    private MensajesError() {
    }

    public static String titulo(Context c, ErrorApp e) {
        switch (e.getTipo()) {
            case SIN_CONEXION: return c.getString(R.string.error_sin_conexion_titulo);
            case TIEMPO_AGOTADO: return c.getString(R.string.error_timeout_titulo);
            case HTTP: return c.getString(R.string.error_http_titulo);
            case NO_ENCONTRADO: return c.getString(R.string.error_no_encontrado_titulo);
            case RESPUESTA_INVALIDA: return c.getString(R.string.error_respuesta_invalida_titulo);
            case BASE_DATOS: return c.getString(R.string.error_bd_titulo);
            case DUPLICADO: return c.getString(R.string.error_duplicado_titulo);
            default: return c.getString(R.string.error_desconocido_titulo);
        }
    }

    public static String mensaje(Context c, ErrorApp e) {
        switch (e.getTipo()) {
            case SIN_CONEXION: return c.getString(R.string.error_sin_conexion);
            case TIEMPO_AGOTADO: return c.getString(R.string.error_timeout);
            case HTTP: return c.getString(R.string.error_http, e.getCodigoHttp());
            case NO_ENCONTRADO: return c.getString(R.string.error_no_encontrado);
            case RESPUESTA_INVALIDA: return c.getString(R.string.error_respuesta_invalida);
            case BASE_DATOS: return c.getString(R.string.error_bd);
            case DUPLICADO: return c.getString(R.string.error_duplicado);
            default: return c.getString(R.string.error_desconocido);
        }
    }

    /** Título + mensaje en una línea (para Snackbars). */
    public static String corto(Context c, ErrorApp e) {
        return titulo(c, e) + ". " + mensaje(c, e);
    }

    @DrawableRes
    public static int icono(ErrorApp e) {
        switch (e.getTipo()) {
            case SIN_CONEXION: return R.drawable.ic_wifi_off;
            case TIEMPO_AGOTADO: return R.drawable.ic_hourglass;
            case HTTP:
            case NO_ENCONTRADO: return R.drawable.ic_cloud_off;
            default: return R.drawable.ic_error;
        }
    }
}
