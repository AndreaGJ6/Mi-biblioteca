package com.proyecto.mibiblioteca.data.remote;

import com.android.volley.NetworkResponse;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;

import java.util.Map;

/**
 * Petición cuya respuesta puede venir vacía (ej. DELETE). Con JsonObjectRequest un cuerpo
 * vacío provocaría ParseError aunque la operación haya sido exitosa.
 */
public class PeticionTexto extends StringRequest {

    private volatile int codigoHttp;

    public PeticionTexto(int metodo, String url, Response.Listener<String> alResponder,
                         Response.ErrorListener alFallar) {
        super(metodo, url, alResponder, alFallar);
    }

    @Override
    public Map<String, String> getHeaders() {
        return RegistroApi.cabeceras();
    }

    @Override
    protected Response<String> parseNetworkResponse(NetworkResponse respuesta) {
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
