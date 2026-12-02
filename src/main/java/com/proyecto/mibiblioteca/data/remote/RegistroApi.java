package com.proyecto.mibiblioteca.data.remote;

import android.util.Log;

import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.VolleyError;

import java.util.HashMap;
import java.util.Map;

/**
 * Cabeceras comunes y registro en Logcat de cada petición.
 * Filtra Logcat por "MiBiblioteca-API" para ver la evidencia de conexión con los servicios.
 */
final class RegistroApi {

    private RegistroApi() {
    }

    static Map<String, String> cabeceras() {
        Map<String, String> h = new HashMap<>();
        h.put("User-Agent", ApiConfig.USER_AGENT);
        h.put("Accept", "application/json");
        return h;
    }

    static void respuesta(Request<?> peticion, NetworkResponse r) {
        int bytes = r.data != null ? r.data.length : 0;
        Log.d(ApiConfig.TAG_LOG, metodo(peticion.getMethod()) + " " + peticion.getUrl()
                + " -> HTTP " + r.statusCode + " (" + r.networkTimeMs + " ms, " + bytes + " bytes)");
    }

    static void error(Request<?> peticion, VolleyError e) {
        String codigo = e.networkResponse != null ? "HTTP " + e.networkResponse.statusCode : "sin respuesta";
        Log.w(ApiConfig.TAG_LOG, metodo(peticion.getMethod()) + " " + peticion.getUrl()
                + " -> ERROR " + e.getClass().getSimpleName() + " (" + codigo + ")");
    }

    static String metodo(int m) {
        switch (m) {
            case Request.Method.GET: return "GET";
            case Request.Method.POST: return "POST";
            case Request.Method.PUT: return "PUT";
            case Request.Method.DELETE: return "DELETE";
            case Request.Method.PATCH: return "PATCH";
            default: return "HTTP(" + m + ")";
        }
    }
}
