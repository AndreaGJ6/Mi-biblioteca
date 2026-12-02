package com.proyecto.mibiblioteca.data.local;

import android.provider.BaseColumns;

/**
 * Contrato de la base de datos: nombres de tablas/columnas y sentencias DDL en un solo lugar.
 * El mismo esquema está documentado en docs/schema.sql.
 */
public final class DbContract {

    public static final String NOMBRE_BD = "mibiblioteca.db";
    public static final int VERSION_BD = 1;

    private DbContract() {
    }

    /** Libros guardados por el usuario (vienen de Open Library o se capturan a mano). */
    public static final class Libros implements BaseColumns {
        public static final String TABLA = "libros";
        public static final String OL_KEY = "ol_key";
        public static final String TITULO = "titulo";
        public static final String AUTOR = "autor";
        public static final String ANIO = "anio";
        public static final String PAGINAS = "paginas";
        public static final String PORTADA_ID = "portada_id";
        public static final String DESCRIPCION = "descripcion";
        public static final String TEMAS = "temas";
        public static final String ESTADO = "estado";
        public static final String CALIFICACION = "calificacion";
        public static final String RESENA = "resena";
        public static final String ORIGEN = "origen";
        public static final String REMOTE_ID = "remote_id";
        public static final String SYNC_ESTADO = "sync_estado";
        public static final String CREADO_EN = "creado_en";
        public static final String ACTUALIZADO_EN = "actualizado_en";

        static final String SQL_CREAR = "CREATE TABLE " + TABLA + " ("
                + _ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + OL_KEY + " TEXT UNIQUE, "
                + TITULO + " TEXT NOT NULL, "
                + AUTOR + " TEXT, "
                + ANIO + " INTEGER NOT NULL DEFAULT 0, "
                + PAGINAS + " INTEGER NOT NULL DEFAULT 0, "
                + PORTADA_ID + " INTEGER NOT NULL DEFAULT 0, "
                + DESCRIPCION + " TEXT, "
                + TEMAS + " TEXT, "
                + ESTADO + " TEXT NOT NULL DEFAULT 'POR_LEER' "
                + "CHECK (" + ESTADO + " IN ('POR_LEER','LEYENDO','LEIDO')), "
                + CALIFICACION + " REAL NOT NULL DEFAULT 0 "
                + "CHECK (" + CALIFICACION + " BETWEEN 0 AND 5), "
                + RESENA + " TEXT, "
                + ORIGEN + " TEXT NOT NULL DEFAULT 'MANUAL' "
                + "CHECK (" + ORIGEN + " IN ('API','MANUAL')), "
                + REMOTE_ID + " TEXT, "
                + SYNC_ESTADO + " TEXT NOT NULL DEFAULT 'PENDIENTE' "
                + "CHECK (" + SYNC_ESTADO + " IN ('PENDIENTE','SINCRONIZADO','ELIMINADO')), "
                + CREADO_EN + " INTEGER NOT NULL, "
                + ACTUALIZADO_EN + " INTEGER NOT NULL"
                + ")";

        static final String SQL_INDICE_ESTADO = "CREATE INDEX idx_libros_estado ON "
                + TABLA + "(" + ESTADO + ")";

        static final String SQL_INDICE_SYNC = "CREATE INDEX idx_libros_sync ON "
                + TABLA + "(" + SYNC_ESTADO + ")";

        private Libros() {
        }
    }

    /** Historial de búsquedas hechas contra Open Library (una fila por término). */
    public static final class Busquedas implements BaseColumns {
        public static final String TABLA = "busquedas";
        public static final String TERMINO = "termino";
        public static final String TOTAL_RESULTADOS = "total_resultados";
        public static final String FECHA = "fecha";

        static final String SQL_CREAR = "CREATE TABLE " + TABLA + " ("
                + _ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + TERMINO + " TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                + TOTAL_RESULTADOS + " INTEGER NOT NULL DEFAULT 0, "
                + FECHA + " INTEGER NOT NULL"
                + ")";

        private Busquedas() {
        }
    }

    /** Caché de resultados de cada búsqueda (relación 1 búsqueda : N resultados). */
    public static final class ResultadosCache implements BaseColumns {
        public static final String TABLA = "resultados_cache";
        public static final String BUSQUEDA_ID = "busqueda_id";
        public static final String POSICION = "posicion";
        public static final String OL_KEY = "ol_key";
        public static final String TITULO = "titulo";
        public static final String AUTOR = "autor";
        public static final String ANIO = "anio";
        public static final String PAGINAS = "paginas";
        public static final String PORTADA_ID = "portada_id";

        static final String SQL_CREAR = "CREATE TABLE " + TABLA + " ("
                + _ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + BUSQUEDA_ID + " INTEGER NOT NULL REFERENCES "
                + Busquedas.TABLA + "(" + Busquedas._ID + ") ON DELETE CASCADE, "
                + POSICION + " INTEGER NOT NULL, "
                + OL_KEY + " TEXT NOT NULL, "
                + TITULO + " TEXT NOT NULL, "
                + AUTOR + " TEXT, "
                + ANIO + " INTEGER NOT NULL DEFAULT 0, "
                + PAGINAS + " INTEGER NOT NULL DEFAULT 0, "
                + PORTADA_ID + " INTEGER NOT NULL DEFAULT 0"
                + ")";

        static final String SQL_INDICE = "CREATE INDEX idx_cache_busqueda ON "
                + TABLA + "(" + BUSQUEDA_ID + ")";

        private ResultadosCache() {
        }
    }
}
