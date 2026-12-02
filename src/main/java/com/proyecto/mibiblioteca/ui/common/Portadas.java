package com.proyecto.mibiblioteca.ui.common;

import com.android.volley.toolbox.ImageLoader;
import com.android.volley.toolbox.NetworkImageView;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.data.remote.OpenLibraryApi;
import com.proyecto.mibiblioteca.model.Libro;

/**
 * Carga de portadas con NetworkImageView de Volley (descarga + caché en memoria + cancelación
 * automática cuando la vista se recicla en el RecyclerView).
 */
public final class Portadas {

    private Portadas() {
    }

    /** Prepara la vista una sola vez: placeholder, imagen de error y esquinas redondeadas. */
    public static void configurar(NetworkImageView vista) {
        vista.setDefaultImageResId(R.drawable.portada_placeholder);
        vista.setErrorImageResId(R.drawable.portada_placeholder);
        vista.setClipToOutline(true); // recorta con la forma redondeada del fondo (bg_portada)
    }

    public static void cargar(NetworkImageView vista, Libro libro, char tamano, ImageLoader loader) {
        // Con URL null, NetworkImageView muestra la imagen por defecto (libros manuales sin portada).
        vista.setImageUrl(OpenLibraryApi.urlPortada(libro.getPortadaId(), tamano), loader);
    }
}
