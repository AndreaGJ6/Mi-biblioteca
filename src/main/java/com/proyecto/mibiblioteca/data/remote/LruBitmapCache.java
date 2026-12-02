package com.proyecto.mibiblioteca.data.remote;

import android.graphics.Bitmap;
import android.util.LruCache;

import com.android.volley.toolbox.ImageLoader;

/**
 * Caché en memoria de portadas para el ImageLoader de Volley.
 * Usa 1/8 de la memoria disponible; al llenarse descarta las imágenes menos usadas (LRU).
 */
public class LruBitmapCache extends LruCache<String, Bitmap> implements ImageLoader.ImageCache {

    public LruBitmapCache() {
        super(tamanoEnKb());
    }

    private static int tamanoEnKb() {
        long memoriaMaxKb = Runtime.getRuntime().maxMemory() / 1024;
        return (int) (memoriaMaxKb / 8);
    }

    @Override
    protected int sizeOf(String clave, Bitmap bitmap) {
        return bitmap.getByteCount() / 1024;
    }

    @Override
    public Bitmap getBitmap(String url) {
        return get(url);
    }

    @Override
    public void putBitmap(String url, Bitmap bitmap) {
        put(url, bitmap);
    }
}
