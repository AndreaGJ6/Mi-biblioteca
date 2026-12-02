package com.proyecto.mibiblioteca.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/**
 * Revisa si el dispositivo tiene una red con acceso a Internet antes de llamar a Volley.
 * Si no hay red, la app va directo a la caché de SQLite en lugar de esperar el timeout.
 */
public final class NetworkUtils {

    private NetworkUtils() {
    }

    public static boolean hayConexion(Context context) {
        ConnectivityManager cm =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network red = cm.getActiveNetwork();
        if (red == null) return false;
        NetworkCapabilities capacidades = cm.getNetworkCapabilities(red);
        return capacidades != null
                && capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
