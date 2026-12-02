package com.proyecto.mibiblioteca.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.proyecto.mibiblioteca.data.local.DbContract.Busquedas;
import com.proyecto.mibiblioteca.data.local.DbContract.ResultadosCache;
import com.proyecto.mibiblioteca.model.Libro;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO del historial de búsquedas y de la caché de resultados descargados con Volley.
 * Permite mostrar resultados aunque no haya Internet (integración local + web).
 */
@WorkerThread
public class BusquedaDao {

    /** Solo se conservan las últimas N búsquedas; las demás se borran (y su caché por CASCADE). */
    public static final int MAX_HISTORIAL = 10;

    /** Datos guardados de una búsqueda previa. */
    public static class Cache {
        public final int total;
        public final long fecha;
        public final List<Libro> libros;

        Cache(int total, long fecha, List<Libro> libros) {
            this.total = total;
            this.fecha = fecha;
            this.libros = libros;
        }
    }

    private final DbHelper helper;

    public BusquedaDao(DbHelper helper) {
        this.helper = helper;
    }

    /**
     * Guarda (o reemplaza) la búsqueda y sus resultados dentro de una transacción.
     */
    public void guardar(String termino, int total, List<Libro> resultados) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put(Busquedas.TERMINO, termino);
            v.put(Busquedas.TOTAL_RESULTADOS, total);
            v.put(Busquedas.FECHA, System.currentTimeMillis());

            long busquedaId = buscarId(db, termino);
            if (busquedaId == -1) {
                busquedaId = db.insertOrThrow(Busquedas.TABLA, null, v);
            } else {
                db.update(Busquedas.TABLA, v, Busquedas._ID + " = ?",
                        new String[]{String.valueOf(busquedaId)});
                db.delete(ResultadosCache.TABLA, ResultadosCache.BUSQUEDA_ID + " = ?",
                        new String[]{String.valueOf(busquedaId)});
            }

            for (int i = 0; i < resultados.size(); i++) {
                Libro l = resultados.get(i);
                ContentValues r = new ContentValues();
                r.put(ResultadosCache.BUSQUEDA_ID, busquedaId);
                r.put(ResultadosCache.POSICION, i);
                r.put(ResultadosCache.OL_KEY, l.getOlKey());
                r.put(ResultadosCache.TITULO, l.getTitulo());
                r.put(ResultadosCache.AUTOR, l.getAutor());
                r.put(ResultadosCache.ANIO, l.getAnio());
                r.put(ResultadosCache.PAGINAS, l.getPaginas());
                r.put(ResultadosCache.PORTADA_ID, l.getPortadaId());
                db.insertOrThrow(ResultadosCache.TABLA, null, r);
            }

            // Limpieza del historial: ON DELETE CASCADE borra los resultados asociados.
            db.execSQL("DELETE FROM " + Busquedas.TABLA + " WHERE " + Busquedas._ID
                    + " NOT IN (SELECT " + Busquedas._ID + " FROM " + Busquedas.TABLA
                    + " ORDER BY " + Busquedas.FECHA + " DESC LIMIT " + MAX_HISTORIAL + ")");

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Términos buscados recientemente, del más nuevo al más viejo. */
    public List<String> recientes(int limite) {
        List<String> terminos = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(Busquedas.TABLA,
                new String[]{Busquedas.TERMINO}, null, null, null, null,
                Busquedas.FECHA + " DESC", String.valueOf(limite))) {
            while (c.moveToNext()) terminos.add(c.getString(0));
        }
        return terminos;
    }

    /** Resultados guardados de un término (consulta con INNER JOIN). Null si no hay caché. */
    @Nullable
    public Cache obtenerCache(String termino) {
        SQLiteDatabase db = helper.getReadableDatabase();
        int total;
        long fecha;
        try (Cursor c = db.query(Busquedas.TABLA,
                new String[]{Busquedas.TOTAL_RESULTADOS, Busquedas.FECHA},
                Busquedas.TERMINO + " = ?", new String[]{termino}, null, null, null)) {
            if (!c.moveToFirst()) return null;
            total = c.getInt(0);
            fecha = c.getLong(1);
        }

        String sql = "SELECT r." + ResultadosCache.OL_KEY + ", r." + ResultadosCache.TITULO
                + ", r." + ResultadosCache.AUTOR + ", r." + ResultadosCache.ANIO
                + ", r." + ResultadosCache.PAGINAS + ", r." + ResultadosCache.PORTADA_ID
                + " FROM " + ResultadosCache.TABLA + " r"
                + " INNER JOIN " + Busquedas.TABLA + " b ON r." + ResultadosCache.BUSQUEDA_ID
                + " = b." + Busquedas._ID
                + " WHERE b." + Busquedas.TERMINO + " = ?"
                + " ORDER BY r." + ResultadosCache.POSICION;

        List<Libro> libros = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, new String[]{termino})) {
            while (c.moveToNext()) {
                Libro l = new Libro();
                l.setOlKey(c.getString(0));
                l.setTitulo(c.getString(1));
                l.setAutor(c.getString(2));
                l.setAnio(c.getInt(3));
                l.setPaginas(c.getInt(4));
                l.setPortadaId(c.getLong(5));
                l.setOrigen(Libro.ORIGEN_API);
                libros.add(l);
            }
        }
        return new Cache(total, fecha, libros);
    }

    public void borrarHistorial() {
        // Gracias a ON DELETE CASCADE también se borran todos los resultados en caché.
        helper.getWritableDatabase().delete(Busquedas.TABLA, null, null);
    }

    private static long buscarId(SQLiteDatabase db, String termino) {
        try (Cursor c = db.query(Busquedas.TABLA, new String[]{Busquedas._ID},
                Busquedas.TERMINO + " = ?", new String[]{termino}, null, null, null)) {
            return c.moveToFirst() ? c.getLong(0) : -1;
        }
    }
}
