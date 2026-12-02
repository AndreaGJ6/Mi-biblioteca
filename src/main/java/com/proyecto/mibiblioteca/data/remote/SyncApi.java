package com.proyecto.mibiblioteca.data.remote;

import android.os.Looper;

import androidx.annotation.WorkerThread;

import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.RequestFuture;
import com.proyecto.mibiblioteca.model.ErrorApp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Cliente REST del servidor de sincronización (json-server o MockAPI):
 * <pre>
 *   GET    /libros        → lista de respaldo
 *   POST   /libros        → crear
 *   PUT    /libros/{id}   → actualizar
 *   DELETE /libros/{id}   → eliminar
 * </pre>
 * Usa {@link RequestFuture} de Volley para hacer las peticiones de forma SÍNCRONA dentro de
 * un hilo de fondo; así la sincronización se escribe paso a paso, sin callbacks anidados.
 * Nunca debe llamarse desde el hilo principal (se valida).
 */
@WorkerThread
public class SyncApi {

    public static final Object TAG = "sync";

    /** Resultado de una petición: código HTTP + cuerpo. */
    public static class Respuesta<T> {
        public final int codigoHttp;
        public final T cuerpo;

        Respuesta(int codigoHttp, T cuerpo) {
            this.codigoHttp = codigoHttp;
            this.cuerpo = cuerpo;
        }
    }

    private final VolleyClient volley;
    private final String urlRecurso;   // ej. http://10.0.2.2:3000/libros

    public SyncApi(VolleyClient volley, String urlBase) {
        this.volley = volley;
        String base = urlBase.endsWith("/") ? urlBase : urlBase + "/";
        this.urlRecurso = base + ApiConfig.RECURSO_LIBROS;
    }

    public String ruta(String remoteId) {
        return "/" + ApiConfig.RECURSO_LIBROS + (remoteId != null ? "/" + remoteId : "");
    }

    /** GET /libros */
    public Respuesta<JSONArray> listar() throws ErrorAppException {
        RequestFuture<JSONArray> futuro = RequestFuture.newFuture();
        PeticionJsonArray p = new PeticionJsonArray(urlRecurso, futuro, futuro);
        JSONArray cuerpo = ejecutar(p, futuro);
        return new Respuesta<>(p.getCodigoHttp(), cuerpo);
    }

    /** POST /libros — regresa el id asignado por el servidor. */
    public Respuesta<String> crear(JSONObject libro) throws ErrorAppException {
        RequestFuture<JSONObject> futuro = RequestFuture.newFuture();
        PeticionJson p = new PeticionJson(Request.Method.POST, urlRecurso, libro, futuro, futuro);
        JSONObject cuerpo = ejecutar(p, futuro);
        try {
            return new Respuesta<>(p.getCodigoHttp(), JsonMapper.idCreado(cuerpo));
        } catch (JSONException e) {
            throw new ErrorAppException(ErrorApp.de(ErrorApp.Tipo.RESPUESTA_INVALIDA, e.getMessage()));
        }
    }

    /** PUT /libros/{id} */
    public Respuesta<JSONObject> actualizar(String remoteId, JSONObject libro) throws ErrorAppException {
        RequestFuture<JSONObject> futuro = RequestFuture.newFuture();
        PeticionJson p = new PeticionJson(Request.Method.PUT, urlRecurso + "/" + remoteId,
                libro, futuro, futuro);
        JSONObject cuerpo = ejecutar(p, futuro);
        return new Respuesta<>(p.getCodigoHttp(), cuerpo);
    }

    /** DELETE /libros/{id} */
    public Respuesta<String> eliminar(String remoteId) throws ErrorAppException {
        RequestFuture<String> futuro = RequestFuture.newFuture();
        PeticionTexto p = new PeticionTexto(Request.Method.DELETE, urlRecurso + "/" + remoteId,
                futuro, futuro);
        String cuerpo = ejecutar(p, futuro);
        return new Respuesta<>(p.getCodigoHttp(), cuerpo);
    }

    private <T> T ejecutar(Request<T> peticion, RequestFuture<T> futuro) throws ErrorAppException {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("SyncApi bloquea el hilo: no llamar desde el hilo principal");
        }
        futuro.setRequest(peticion);
        peticion.setShouldCache(false); // el respaldo siempre se lee/escribe directo del servidor
        volley.agregar(peticion, TAG);
        try {
            // Un poco más que el timeout de Volley para que primero salte el TimeoutError de Volley.
            return futuro.get(ApiConfig.TIMEOUT_MS + 5_000L, TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            Throwable causa = e.getCause();
            if (causa instanceof VolleyError) {
                throw new ErrorAppException(ErrorMapper.mapear((VolleyError) causa));
            }
            throw new ErrorAppException(ErrorApp.de(ErrorApp.Tipo.DESCONOCIDO, String.valueOf(causa)));
        } catch (TimeoutException e) {
            peticion.cancel();
            throw new ErrorAppException(ErrorApp.de(ErrorApp.Tipo.TIEMPO_AGOTADO, "RequestFuture timeout"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            peticion.cancel();
            throw new ErrorAppException(ErrorApp.de(ErrorApp.Tipo.DESCONOCIDO, "Sincronización interrumpida"));
        }
    }
}
