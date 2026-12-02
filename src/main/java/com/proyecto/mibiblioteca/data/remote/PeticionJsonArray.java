package com.proyecto.mibiblioteca.data.remote;

import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONArray;

import java.util.Map;

/**
 * GET que regresa un arreglo JSON (ej. GET /libros del servidor de sincronización).
 */
public class PeticionJsonArray extends JsonArrayRequest {

    private volatile int codigoHttp;

    public PeticionJsonArray(String url, Response.Listener<JSONArray> alResponder,
                             Response.ErrorListener alFallar) {
        super(Request.Method.GET, url, null, alResponder, alFallar);
    }

    @Override
    public Map<String, String> getHeaders() {
        return RegistroApi.cabeceras();
    }

    @Override
    protected Response<JSONArray> parseNetworkResponse(NetworkResponse respuesta) {
        codigoHttp = respuesta.statusCode;
        RegistroApi.respuesta(this, respuesta);
        return super.parseNetworkResponse(respuesta);
    }

    @Override
    public void deliverError(VolleyError error) {
        RegistroApi.error(this, error);
        super.deliverError(error);
    }

    public int getCodigoHttp() {
        return codigoHttp;
    }
}
