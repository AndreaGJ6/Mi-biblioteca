package com.proyecto.mibiblioteca.data.remote;

import android.net.Uri;

import androidx.annotation.Nullable;

import com.android.volley.Request;
import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.model.DetalleObra;
import com.proyecto.mibiblioteca.model.ErrorApp;

import org.json.JSONException;

/**
 * Cliente de la API pública de Open Library (https://openlibrary.org/developers/api).
 * Peticiones GET asíncronas con Volley: la respuesta llega en el hilo principal.
 */
public class OpenLibraryApi {

    private final VolleyClient volley;

    public OpenLibraryApi(VolleyClient volley) {
        this.volley = volley;
    }

    /** GET /search.json?q=... — busca libros por título, autor o ISBN. */
    public void buscar(String termino, Object tag,
                       CallbackResultado<JsonMapper.BusquedaRemota> callback) {
        String url = ApiConfig.OPEN_LIBRARY_BASE + "/search.json"
                + "?q=" + Uri.encode(termino)
                + "&fields=" + ApiConfig.CAMPOS_BUSQUEDA
                + "&limit=" + ApiConfig.LIMITE_RESULTADOS;

        PeticionJson peticion = new PeticionJson(Request.Method.GET, url, null,
                respuesta -> {
                    try {
                        callback.onExito(JsonMapper.parsearBusqueda(respuesta));
                    } catch (JSONException e) {
                        callback.onError(ErrorApp.de(ErrorApp.Tipo.RESPUESTA_INVALIDA, e.getMessage()));
                    }
                },
                error -> callback.onError(ErrorMapper.mapear(error)));
        volley.agregar(peticion, tag);
    }

    /** GET /works/{id}.json — descripción, temas y portada de una obra. */
    public void detalleObra(String olKey, Object tag, CallbackResultado<DetalleObra> callback) {
        String url = ApiConfig.OPEN_LIBRARY_BASE + olKey + ".json";
        PeticionJson peticion = new PeticionJson(Request.Method.GET, url, null,
                respuesta -> callback.onExito(JsonMapper.parsearDetalleObra(respuesta)),
                error -> callback.onError(ErrorMapper.mapear(error)));
        volley.agregar(peticion, tag);
    }

    /**
     * URL de la portada en el Covers API.
     *
     * @param tamano 'S', 'M' o 'L'
     */
    @Nullable
    public static String urlPortada(long portadaId, char tamano) {
        if (portadaId <= 0) return null;
        return ApiConfig.COVERS_BASE + portadaId + "-" + tamano + ".jpg";
    }
}
