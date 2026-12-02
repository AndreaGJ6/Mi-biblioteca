package com.proyecto.mibiblioteca.data.remote;

/**
 * Configuración central de los servicios web.
 */
public final class ApiConfig {

    // ---------- Open Library (API pública, HTTPS, sin API key) ----------
    public static final String OPEN_LIBRARY_BASE = "https://openlibrary.org";
    public static final String COVERS_BASE = "https://covers.openlibrary.org/b/id/";
    /** Campos que pedimos en /search.json para que la respuesta sea ligera. */
    public static final String CAMPOS_BUSQUEDA =
            "key,title,author_name,first_publish_year,cover_i,number_of_pages_median";
    public static final int LIMITE_RESULTADOS = 30;

    // ---------- Servidor de sincronización (json-server / MockAPI) ----------
    /** 10.0.2.2 es la PC anfitriona vista desde el emulador de Android Studio. */
    public static final String SYNC_URL_POR_DEFECTO = "http://10.0.2.2:3000/";
    public static final String RECURSO_LIBROS = "libros";

    // ---------- Comportamiento de red ----------
    public static final int TIMEOUT_MS = 10_000;
    /** Reintentos solo para GET; POST/PUT/DELETE no se reintentan para no duplicar operaciones. */
    public static final int REINTENTOS_GET = 1;

    /** Open Library pide identificar la app con un User-Agent propio. */
    public static final String USER_AGENT = "MiBiblioteca/1.0 (Proyecto escolar Android; Volley)";

    /** Etiqueta de Logcat para ver todas las peticiones (evidencia de conexión). */
    public static final String TAG_LOG = "MiBiblioteca-API";

    private ApiConfig() {
    }
}
