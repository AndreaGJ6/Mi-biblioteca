package com.proyecto.mibiblioteca.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Entidad principal. Representa tanto un resultado de Open Library (id = 0, aún no guardado)
 * como un registro de la tabla "libros" de SQLite (id &gt; 0).
 */
public class Libro implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ORIGEN_API = "API";
    public static final String ORIGEN_MANUAL = "MANUAL";

    private long id;                 // _id en SQLite (0 = no guardado)
    private String olKey;            // clave de Open Library, ej. "/works/OL274505W" (null si es manual)
    private String titulo;
    private String autor;
    private int anio;                // 0 = desconocido
    private int paginas;             // 0 = desconocido
    private long portadaId;          // cover_i de Open Library (0 = sin portada)
    private String descripcion;
    private String temas;            // temas separados por coma
    private EstadoLectura estado = EstadoLectura.POR_LEER;
    private float calificacion;      // 0..5
    private String resena;
    private String origen = ORIGEN_MANUAL;
    private String remoteId;         // id en el servidor de sincronización
    private EstadoSync syncEstado = EstadoSync.PENDIENTE;
    private long creadoEn;
    private long actualizadoEn;

    /** Campo solo de UI (no se guarda): indica si un resultado de búsqueda ya está en la biblioteca. */
    private transient boolean enBiblioteca;

    public Libro() {
    }

    /** Constructor copia: se usa para respaldos (deshacer eliminación). */
    public Libro(Libro otro) {
        this.id = otro.id;
        this.olKey = otro.olKey;
        this.titulo = otro.titulo;
        this.autor = otro.autor;
        this.anio = otro.anio;
        this.paginas = otro.paginas;
        this.portadaId = otro.portadaId;
        this.descripcion = otro.descripcion;
        this.temas = otro.temas;
        this.estado = otro.estado;
        this.calificacion = otro.calificacion;
        this.resena = otro.resena;
        this.origen = otro.origen;
        this.remoteId = otro.remoteId;
        this.syncEstado = otro.syncEstado;
        this.creadoEn = otro.creadoEn;
        this.actualizadoEn = otro.actualizadoEn;
        this.enBiblioteca = otro.enBiblioteca;
    }

    public boolean estaGuardado() {
        return id > 0;
    }

    public boolean tienePortada() {
        return portadaId > 0;
    }

    public boolean esDeOpenLibrary() {
        return olKey != null && !olKey.isEmpty();
    }

    // ---------- Getters / setters ----------

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getOlKey() { return olKey; }
    public void setOlKey(String olKey) { this.olKey = olKey; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }

    public int getAnio() { return anio; }
    public void setAnio(int anio) { this.anio = anio; }

    public int getPaginas() { return paginas; }
    public void setPaginas(int paginas) { this.paginas = paginas; }

    public long getPortadaId() { return portadaId; }
    public void setPortadaId(long portadaId) { this.portadaId = portadaId; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getTemas() { return temas; }
    public void setTemas(String temas) { this.temas = temas; }

    public EstadoLectura getEstado() { return estado; }
    public void setEstado(EstadoLectura estado) { this.estado = estado; }

    public float getCalificacion() { return calificacion; }
    public void setCalificacion(float calificacion) { this.calificacion = calificacion; }

    public String getResena() { return resena; }
    public void setResena(String resena) { this.resena = resena; }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public String getRemoteId() { return remoteId; }
    public void setRemoteId(String remoteId) { this.remoteId = remoteId; }

    public EstadoSync getSyncEstado() { return syncEstado; }
    public void setSyncEstado(EstadoSync syncEstado) { this.syncEstado = syncEstado; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }

    public long getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(long actualizadoEn) { this.actualizadoEn = actualizadoEn; }

    public boolean isEnBiblioteca() { return enBiblioteca; }
    public void setEnBiblioteca(boolean enBiblioteca) { this.enBiblioteca = enBiblioteca; }

    /** Compara todos los campos visibles; lo usa DiffUtil para animar solo los cambios reales. */
    public boolean mismoContenido(Libro o) {
        if (o == null) return false;
        return id == o.id
                && anio == o.anio
                && paginas == o.paginas
                && portadaId == o.portadaId
                && Float.compare(calificacion, o.calificacion) == 0
                && actualizadoEn == o.actualizadoEn
                && enBiblioteca == o.enBiblioteca
                && estado == o.estado
                && syncEstado == o.syncEstado
                && Objects.equals(olKey, o.olKey)
                && Objects.equals(titulo, o.titulo)
                && Objects.equals(autor, o.autor)
                && Objects.equals(resena, o.resena);
    }
}
