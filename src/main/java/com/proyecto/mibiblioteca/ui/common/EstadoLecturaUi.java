package com.proyecto.mibiblioteca.ui.common;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.EstadoLectura;

/**
 * Presentación del estado de lectura: texto y colores de la etiqueta.
 * (El modelo no conoce recursos de Android; esa responsabilidad es de la UI.)
 */
public final class EstadoLecturaUi {

    private EstadoLecturaUi() {
    }

    @StringRes
    public static int etiqueta(EstadoLectura estado) {
        switch (estado) {
            case LEYENDO: return R.string.estado_leyendo;
            case LEIDO: return R.string.estado_leido;
            default: return R.string.estado_por_leer;
        }
    }

    /** Pinta un TextView con estilo Widget.MiBiblioteca.Etiqueta según el estado. */
    public static void aplicar(TextView etiqueta, EstadoLectura estado) {
        int fondo, texto;
        switch (estado) {
            case LEYENDO:
                fondo = R.color.estado_leyendo_fondo;
                texto = R.color.estado_leyendo_texto;
                break;
            case LEIDO:
                fondo = R.color.estado_leido_fondo;
                texto = R.color.estado_leido_texto;
                break;
            default:
                fondo = R.color.estado_por_leer_fondo;
                texto = R.color.estado_por_leer_texto;
        }
        etiqueta.setText(etiqueta(estado));
        ViewCompat.setBackgroundTintList(etiqueta,
                ColorStateList.valueOf(ContextCompat.getColor(etiqueta.getContext(), fondo)));
        etiqueta.setTextColor(ContextCompat.getColor(etiqueta.getContext(), texto));
    }
}
