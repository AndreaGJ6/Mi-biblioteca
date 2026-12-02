package com.proyecto.mibiblioteca.data.remote;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.ImageLoader;
import com.android.volley.toolbox.Volley;

/**
 * Singleton con la única RequestQueue de Volley de la app (recomendación oficial de Volley).
 * <p>
 * Usa el ApplicationContext: si guardara una Activity, la cola (que vive toda la app)
 * impediría que el recolector de basura liberara esa Activity → fuga de memoria.
 */
public final class VolleyClient {

    private static volatile VolleyClient instancia;

    private final RequestQueue cola;
    private final ImageLoader imageLoader;

    private VolleyClient(Context appContext) {
        cola = Volley.newRequestQueue(appContext);
        imageLoader = new ImageLoader(cola, new LruBitmapCache());
    }

    public static VolleyClient getInstance(Context context) {
        if (instancia == null) {
            synchronized (VolleyClient.class) {
                if (instancia == null) {
                    instancia = new VolleyClient(context.getApplicationContext());
                }
            }
        }
        return instancia;
    }

    /**
     * Encola una petición con timeout y política de reintentos uniformes.
     *
     * @param tag etiqueta para poder cancelar todas las peticiones de una pantalla.
     */
    public <T> void agregar(Request<T> peticion, Object tag) {
        boolean esGet = peticion.getMethod() == Request.Method.GET;
        int reintentos = esGet ? ApiConfig.REINTENTOS_GET : 0;
        peticion.setRetryPolicy(new DefaultRetryPolicy(
                ApiConfig.TIMEOUT_MS, reintentos, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        // Volley guarda en caché TODAS las respuestas por defecto; POST/PUT/DELETE nunca deben
        // contestarse desde la caché (se repetiría una respuesta vieja sin llegar al servidor).
        if (!esGet) peticion.setShouldCache(false);
        peticion.setTag(tag);
        cola.add(peticion);
    }

    /** Cancela las peticiones pendientes de una etiqueta (se llama en ViewModel.onCleared). */
    public void cancelar(Object tag) {
        cola.cancelAll(tag);
    }

    /** Cargador de imágenes de Volley con caché en memoria (portadas). */
    public ImageLoader getImageLoader() {
        return imageLoader;
    }
}
