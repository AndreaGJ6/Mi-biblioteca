package com.proyecto.mibiblioteca.data.remote;

import androidx.annotation.Nullable;

import com.android.volley.NetworkResponse;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONObject;

import java.util.Map;

/**
 * JsonObjectRequest con cabeceras propias, registro en Logcat y acceso al código HTTP.
 * Se usa para GET (Open Library) y para POST/PUT (sincronización).
 */
public class PeticionJson extends JsonObjectRequest {

    private volatile int codigoHttp;

    public PeticionJson(int metodo, String url, @Nullable JSONObject cuerpo,
                        Response.Listener<JSONObject> alResponder,
                        Response.ErrorListener alFallar) {
        super(metodo, url, cuerpo, alResponder, alFallar);
    }

    @Override
    public Map<String, String> getHeaders() {
        return RegistroApi.cabeceras();
    }

    @Override
    protected Response<JSONObject> parseNetworkResponse(NetworkResponse respuesta) {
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
