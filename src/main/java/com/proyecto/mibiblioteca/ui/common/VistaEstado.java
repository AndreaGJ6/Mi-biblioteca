package com.proyecto.mibiblioteca.ui.common;

import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.ErrorApp;

/**
 * Controla el layout reutilizable view_estado.xml: cargando, vacío o error (con botón de acción).
 * Todas las pantallas muestran los estados con el mismo diseño → consistencia visual.
 */
public class VistaEstado {

    private final View contenedor;
    private final View progreso;
    private final ImageView icono;
    private final TextView titulo;
    private final TextView mensaje;
    private final Button boton;

    public VistaEstado(View raiz) {
        contenedor = raiz.findViewById(R.id.estado_contenedor);
        progreso = raiz.findViewById(R.id.estado_progreso);
        icono = raiz.findViewById(R.id.estado_icono);
        titulo = raiz.findViewById(R.id.estado_titulo);
        mensaje = raiz.findViewById(R.id.estado_mensaje);
        boton = raiz.findViewById(R.id.estado_boton);
    }

    public void mostrarCargando(CharSequence texto) {
        contenedor.setVisibility(View.VISIBLE);
        progreso.setVisibility(View.VISIBLE);
        icono.setVisibility(View.GONE);
        titulo.setVisibility(View.GONE);
        mensaje.setText(texto);
        mensaje.setVisibility(View.VISIBLE);
        boton.setVisibility(View.GONE);
    }

    public void mostrarMensaje(@DrawableRes int iconoRes, CharSequence textoTitulo,
                               CharSequence textoMensaje, @Nullable CharSequence textoBoton,
                               @Nullable View.OnClickListener accion) {
        contenedor.setVisibility(View.VISIBLE);
        progreso.setVisibility(View.GONE);
        icono.setImageResource(iconoRes);
        icono.setVisibility(View.VISIBLE);
        titulo.setText(textoTitulo);
        titulo.setVisibility(View.VISIBLE);
        mensaje.setText(textoMensaje);
        mensaje.setVisibility(textoMensaje != null ? View.VISIBLE : View.GONE);
        if (textoBoton != null && accion != null) {
            boton.setText(textoBoton);
            boton.setOnClickListener(accion);
            boton.setVisibility(View.VISIBLE);
        } else {
            boton.setVisibility(View.GONE);
        }
    }

    public void mostrarError(ErrorApp error, @Nullable View.OnClickListener reintentar) {
        mostrarMensaje(MensajesError.icono(error),
                MensajesError.titulo(contenedor.getContext(), error),
                MensajesError.mensaje(contenedor.getContext(), error),
                reintentar != null ? contenedor.getContext().getString(R.string.accion_reintentar) : null,
                reintentar);
    }

    public void ocultar() {
        contenedor.setVisibility(View.GONE);
    }
}
