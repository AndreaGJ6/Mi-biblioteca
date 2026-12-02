package com.proyecto.mibiblioteca.util;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Con targetSdk 35 Android dibuja de borde a borde (edge-to-edge). Este método agrega como
 * padding el espacio de la barra de estado, la barra de navegación, el notch y el teclado,
 * para que ningún contenido quede tapado (vertical, horizontal y con teclado abierto).
 */
public final class InsetsUtils {

    private InsetsUtils() {
    }

    public static void aplicarInsetsSistema(View raiz) {
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets teclado = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, Math.max(barras.bottom, teclado.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
