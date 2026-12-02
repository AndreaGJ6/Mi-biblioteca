package com.proyecto.mibiblioteca.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.proyecto.mibiblioteca.data.remote.ApiConfig;

/**
 * Configuración simple del usuario (SharedPreferences): URL del servidor y última sincronización.
 * Permite cambiar la IP del servidor desde la app, sin recompilar.
 */
public final class Preferencias {

    private static final String ARCHIVO = "config_mibiblioteca";
    private static final String CLAVE_URL_SYNC = "url_sync";
    private static final String CLAVE_ULTIMA_SYNC = "ultima_sync";

    private final SharedPreferences prefs;

    public Preferencias(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public String getUrlSync() {
        return prefs.getString(CLAVE_URL_SYNC, ApiConfig.SYNC_URL_POR_DEFECTO);
    }

    public void setUrlSync(String url) {
        prefs.edit().putString(CLAVE_URL_SYNC, url).apply();
    }

    public long getUltimaSync() {
        return prefs.getLong(CLAVE_ULTIMA_SYNC, 0);
    }

    public void setUltimaSync(long fecha) {
        prefs.edit().putLong(CLAVE_ULTIMA_SYNC, fecha).apply();
    }
}
