package com.proyecto.mibiblioteca.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Ayudante de SQLite (patrón Singleton).
 * <p>
 * - Una sola instancia para toda la app evita abrir varias conexiones y bloqueos.
 * - Usa el ApplicationContext para no retener una Activity (evita fugas de memoria).
 * - La conexión NO se cierra después de cada consulta: SQLiteOpenHelper la reutiliza y
 *   Android la libera cuando el proceso termina (recomendación oficial).
 * - Las consultas se ejecutan siempre fuera del hilo principal (ver AppExecutors).
 */
public final class DbHelper extends SQLiteOpenHelper {

    private static volatile DbHelper instancia;

    public static DbHelper getInstance(Context context) {
        if (instancia == null) {
            synchronized (DbHelper.class) {
                if (instancia == null) {
                    instancia = new DbHelper(context.getApplicationContext());
                }
            }
        }
        return instancia;
    }

    private DbHelper(Context appContext) {
        super(appContext, DbContract.NOMBRE_BD, null, DbContract.VERSION_BD);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Necesario para que funcione ON DELETE CASCADE entre busquedas y resultados_cache.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(DbContract.Libros.SQL_CREAR);
        db.execSQL(DbContract.Libros.SQL_INDICE_ESTADO);
        db.execSQL(DbContract.Libros.SQL_INDICE_SYNC);
        db.execSQL(DbContract.Busquedas.SQL_CREAR);
        db.execSQL(DbContract.ResultadosCache.SQL_CREAR);
        db.execSQL(DbContract.ResultadosCache.SQL_INDICE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int versionAnterior, int versionNueva) {
        // Versión 1: no hay migraciones todavía. Cuando cambie el esquema se agrega, por ejemplo:
        // if (versionAnterior < 2) { db.execSQL("ALTER TABLE libros ADD COLUMN isbn TEXT"); }
        // Así se conservan los datos del usuario en lugar de borrar las tablas.
    }
}
