package com.proyecto.mibiblioteca.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.proyecto.mibiblioteca.data.local.DbContract.Libros;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.EstadoSync;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.ResumenSync;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DAO (Data Access Object) de la tabla "libros": encapsula TODO el SQL del CRUD.
 * Ninguna Activity ni ViewModel escribe SQL; solo llaman a estos métodos a través del repositorio.
 * Todos los métodos son bloqueantes: deben llamarse desde un hilo de fondo.
 */
@WorkerThread
public class LibroDao {

    private static final String NO_ELIMINADO =
            Libros.SYNC_ESTADO + " != '" + EstadoSync.ELIMINADO.name() + "'";

    private final DbHelper helper;

    public LibroDao(DbHelper helper) {
        this.helper = helper;
    }

    // ===================== CREATE =====================

    /** Inserta un libro nuevo. Lanza SQLException si se viola una restricción (ej. ol_key repetido). */
    public long insertar(Libro libro) throws SQLException {
        long ahora = System.currentTimeMillis();
        libro.setCreadoEn(ahora);
        libro.setActualizadoEn(ahora);
        libro.setSyncEstado(EstadoSync.PENDIENTE);
        long id = escritura().insertOrThrow(Libros.TABLA, null, aValores(libro));
        libro.setId(id);
        return id;
    }

    /** Inserta un registro que llegó del servidor (ya sincronizado). */
    public long insertarDesdeServidor(Libro libro) throws SQLException {
        long ahora = System.currentTimeMillis();
        if (libro.getCreadoEn() <= 0) libro.setCreadoEn(ahora);
        if (libro.getActualizadoEn() <= 0) libro.setActualizadoEn(ahora);
        libro.setSyncEstado(EstadoSync.SINCRONIZADO);
        long id = escritura().insertOrThrow(Libros.TABLA, null, aValores(libro));
        libro.setId(id);
        return id;
    }

    /** Vuelve a insertar un libro tal como estaba (deshacer eliminación). Conserva su _id. */
    public void restaurar(Libro respaldo) {
        ContentValues v = aValores(respaldo);
        v.put(Libros._ID, respaldo.getId());
        escritura().insertWithOnConflict(Libros.TABLA, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ===================== READ =====================

    @Nullable
    public Libro obtenerPorId(long id) {
        return primero(Libros._ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Busca por clave de Open Library, incluyendo los marcados como ELIMINADO. */
    @Nullable
    public Libro obtenerPorOlKey(String olKey) {
        return primero(Libros.OL_KEY + " = ?", new String[]{olKey});
    }

    @Nullable
    public Libro obtenerPorRemoteId(String remoteId) {
        return primero(Libros.REMOTE_ID + " = ?", new String[]{remoteId});
    }

    /** Lista los libros visibles (no eliminados), opcionalmente filtrados por estado de lectura. */
    public List<Libro> listar(@Nullable EstadoLectura filtro) {
        String where = NO_ELIMINADO;
        String[] args = null;
        if (filtro != null) {
            where += " AND " + Libros.ESTADO + " = ?";
            args = new String[]{filtro.name()};
        }
        return consultar(where, args, Libros.ACTUALIZADO_EN + " DESC");
    }

    /** Conteo por estado de lectura con GROUP BY (para los chips de filtro). */
    public Map<EstadoLectura, Integer> contarPorEstado() {
        Map<EstadoLectura, Integer> conteo = new EnumMap<>(EstadoLectura.class);
        for (EstadoLectura e : EstadoLectura.values()) conteo.put(e, 0);
        String sql = "SELECT " + Libros.ESTADO + ", COUNT(*) FROM " + Libros.TABLA
                + " WHERE " + NO_ELIMINADO + " GROUP BY " + Libros.ESTADO;
        try (Cursor c = lectura().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                conteo.put(EstadoLectura.desdeTexto(c.getString(0)), c.getInt(1));
            }
        }
        return conteo;
    }

    /** Devuelve cuáles de las claves recibidas ya están en la biblioteca. */
    public Set<String> olKeysExistentes(Collection<String> olKeys) {
        Set<String> existentes = new HashSet<>();
        if (olKeys == null || olKeys.isEmpty()) return existentes;

        StringBuilder marcadores = new StringBuilder();
        String[] args = new String[olKeys.size()];
        int i = 0;
        for (String key : olKeys) {
            if (i > 0) marcadores.append(',');
            marcadores.append('?');
            args[i++] = key;
        }
        String where = Libros.OL_KEY + " IN (" + marcadores + ") AND " + NO_ELIMINADO;
        try (Cursor c = lectura().query(Libros.TABLA, new String[]{Libros.OL_KEY},
                where, args, null, null, null)) {
            while (c.moveToNext()) existentes.add(c.getString(0));
        }
        return existentes;
    }

    /** Registros con cambios locales que faltan por subir al servidor. */
    public List<Libro> listarPendientesSync() {
        String where = Libros.SYNC_ESTADO + " IN (?, ?)";
        String[] args = {EstadoSync.PENDIENTE.name(), EstadoSync.ELIMINADO.name()};
        return consultar(where, args, Libros.ACTUALIZADO_EN + " ASC");
    }

    public ResumenSync resumenSync() {
        int pendientes = 0, eliminados = 0, sincronizados = 0;
        String sql = "SELECT " + Libros.SYNC_ESTADO + ", COUNT(*) FROM " + Libros.TABLA
                + " GROUP BY " + Libros.SYNC_ESTADO;
        try (Cursor c = lectura().rawQuery(sql, null)) {
            while (c.moveToNext()) {
                int n = c.getInt(1);
                switch (EstadoSync.desdeTexto(c.getString(0))) {
                    case PENDIENTE: pendientes = n; break;
                    case ELIMINADO: eliminados = n; break;
                    case SINCRONIZADO: sincronizados = n; break;
                }
            }
        }
        return new ResumenSync(pendientes, eliminados, sincronizados);
    }

    // ===================== UPDATE =====================

    /** Actualiza un libro editado por el usuario y lo marca como PENDIENTE de sincronizar. */
    public int actualizar(Libro libro) {
        libro.setActualizadoEn(System.currentTimeMillis());
        libro.setSyncEstado(EstadoSync.PENDIENTE);
        return escritura().update(Libros.TABLA, aValores(libro),
                Libros._ID + " = ?", new String[]{String.valueOf(libro.getId())});
    }

    /** Guarda la descripción/temas descargados de la API (caché); no cambia el estado de sync. */
    public int actualizarDetalle(long id, String descripcion, String temas, long portadaId) {
        ContentValues v = new ContentValues();
        v.put(Libros.DESCRIPCION, descripcion);
        v.put(Libros.TEMAS, temas);
        if (portadaId > 0) v.put(Libros.PORTADA_ID, portadaId);
        return escritura().update(Libros.TABLA, v, Libros._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public void guardarRemoteId(long id, String remoteId) {
        ContentValues v = new ContentValues();
        v.put(Libros.REMOTE_ID, remoteId);
        escritura().update(Libros.TABLA, v, Libros._ID + " = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Marca como SINCRONIZADO solo si el registro no cambió mientras se subía
     * (bloqueo optimista con actualizado_en). Si cambió, queda PENDIENTE para la próxima vez.
     */
    public boolean marcarSincronizado(long id, long actualizadoEnLeido) {
        ContentValues v = new ContentValues();
        v.put(Libros.SYNC_ESTADO, EstadoSync.SINCRONIZADO.name());
        int filas = escritura().update(Libros.TABLA, v,
                Libros._ID + " = ? AND " + Libros.ACTUALIZADO_EN + " = ?",
                new String[]{String.valueOf(id), String.valueOf(actualizadoEnLeido)});
        return filas > 0;
    }

    /** Sobrescribe un registro local con la versión del servidor. */
    public int actualizarDesdeServidor(long idLocal, Libro delServidor) {
        delServidor.setId(idLocal);
        delServidor.setSyncEstado(EstadoSync.SINCRONIZADO);
        if (delServidor.getActualizadoEn() <= 0) {
            delServidor.setActualizadoEn(System.currentTimeMillis());
        }
        ContentValues v = aValores(delServidor);
        v.remove(Libros.CREADO_EN);
        return escritura().update(Libros.TABLA, v, Libros._ID + " = ?",
                new String[]{String.valueOf(idLocal)});
    }

    /** Eliminación lógica: se oculta y queda pendiente el DELETE en el servidor. */
    public int marcarEliminado(long id) {
        ContentValues v = new ContentValues();
        v.put(Libros.SYNC_ESTADO, EstadoSync.ELIMINADO.name());
        v.put(Libros.ACTUALIZADO_EN, System.currentTimeMillis());
        return escritura().update(Libros.TABLA, v, Libros._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    // ===================== DELETE =====================

    /** Eliminación física (el registro nunca llegó al servidor o el servidor ya lo borró). */
    public int eliminarFisico(long id) {
        return escritura().delete(Libros.TABLA, Libros._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    // ===================== Transacciones =====================

    /** Ejecuta varias operaciones como una sola unidad: o se guardan todas o ninguna. */
    public void enTransaccion(Runnable operaciones) {
        SQLiteDatabase db = escritura();
        db.beginTransaction();
        try {
            operaciones.run();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ===================== Utilidades privadas =====================

    private SQLiteDatabase lectura() {
        return helper.getReadableDatabase();
    }

    private SQLiteDatabase escritura() {
        return helper.getWritableDatabase();
    }

    @Nullable
    private Libro primero(String where, String[] args) {
        try (Cursor c = lectura().query(Libros.TABLA, null, where, args, null, null, null, "1")) {
            return c.moveToFirst() ? desdeCursor(c) : null;
        }
    }

    private List<Libro> consultar(String where, String[] args, String orden) {
        List<Libro> lista = new ArrayList<>();
        // try-with-resources: el Cursor se cierra siempre, incluso si hay excepción.
        try (Cursor c = lectura().query(Libros.TABLA, null, where, args, null, null, orden)) {
            while (c.moveToNext()) lista.add(desdeCursor(c));
        }
        return lista;
    }

    private static ContentValues aValores(Libro l) {
        ContentValues v = new ContentValues();
        if (l.getOlKey() != null) v.put(Libros.OL_KEY, l.getOlKey());
        else v.putNull(Libros.OL_KEY);
        v.put(Libros.TITULO, l.getTitulo());
        v.put(Libros.AUTOR, l.getAutor());
        v.put(Libros.ANIO, l.getAnio());
        v.put(Libros.PAGINAS, l.getPaginas());
        v.put(Libros.PORTADA_ID, l.getPortadaId());
        v.put(Libros.DESCRIPCION, l.getDescripcion());
        v.put(Libros.TEMAS, l.getTemas());
        v.put(Libros.ESTADO, l.getEstado().name());
        v.put(Libros.CALIFICACION, l.getCalificacion());
        v.put(Libros.RESENA, l.getResena());
        v.put(Libros.ORIGEN, l.getOrigen());
        v.put(Libros.REMOTE_ID, l.getRemoteId());
        v.put(Libros.SYNC_ESTADO, l.getSyncEstado().name());
        v.put(Libros.CREADO_EN, l.getCreadoEn());
        v.put(Libros.ACTUALIZADO_EN, l.getActualizadoEn());
        return v;
    }

    private static Libro desdeCursor(Cursor c) {
        Libro l = new Libro();
        l.setId(c.getLong(c.getColumnIndexOrThrow(Libros._ID)));
        l.setOlKey(c.getString(c.getColumnIndexOrThrow(Libros.OL_KEY)));
        l.setTitulo(c.getString(c.getColumnIndexOrThrow(Libros.TITULO)));
        l.setAutor(c.getString(c.getColumnIndexOrThrow(Libros.AUTOR)));
        l.setAnio(c.getInt(c.getColumnIndexOrThrow(Libros.ANIO)));
        l.setPaginas(c.getInt(c.getColumnIndexOrThrow(Libros.PAGINAS)));
        l.setPortadaId(c.getLong(c.getColumnIndexOrThrow(Libros.PORTADA_ID)));
        l.setDescripcion(c.getString(c.getColumnIndexOrThrow(Libros.DESCRIPCION)));
        l.setTemas(c.getString(c.getColumnIndexOrThrow(Libros.TEMAS)));
        l.setEstado(EstadoLectura.desdeTexto(c.getString(c.getColumnIndexOrThrow(Libros.ESTADO))));
        l.setCalificacion(c.getFloat(c.getColumnIndexOrThrow(Libros.CALIFICACION)));
        l.setResena(c.getString(c.getColumnIndexOrThrow(Libros.RESENA)));
        l.setOrigen(c.getString(c.getColumnIndexOrThrow(Libros.ORIGEN)));
        l.setRemoteId(c.getString(c.getColumnIndexOrThrow(Libros.REMOTE_ID)));
        l.setSyncEstado(EstadoSync.desdeTexto(c.getString(c.getColumnIndexOrThrow(Libros.SYNC_ESTADO))));
        l.setCreadoEn(c.getLong(c.getColumnIndexOrThrow(Libros.CREADO_EN)));
        l.setActualizadoEn(c.getLong(c.getColumnIndexOrThrow(Libros.ACTUALIZADO_EN)));
        return l;
    }
}
