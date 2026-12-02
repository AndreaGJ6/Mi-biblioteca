package com.proyecto.mibiblioteca.util;

import android.content.Context;
import android.text.format.DateUtils;

/**
 * Formato de fechas relativo ("hace 5 minutos") respetando el idioma del dispositivo.
 */
public final class Formatos {

    private Formatos() {
    }

    public static CharSequence haceCuanto(Context context, long fecha) {
        return DateUtils.getRelativeTimeSpanString(fecha, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE);
    }
}
