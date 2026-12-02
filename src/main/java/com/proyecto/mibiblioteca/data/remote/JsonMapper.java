package com.proyecto.mibiblioteca.data.remote;

import com.proyecto.mibiblioteca.model.DetalleObra;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.EstadoSync;
import com.proyecto.mibiblioteca.model.Libro;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Conversión JSON ⇄ modelo. No depende de Android, por eso tiene pruebas unitarias
 * (app/src/test/.../JsonMapperTest.java).
 * <p>
 * Regla general: los campos opcionales que falten o vengan en null no rompen el parseo;
 * solo se rechaza la respuesta si falta su estructura principal.
 */
public final class JsonMapper {

    private static final int MAX_AUTORES = 2;
    private static final int MAX_TEMAS = 8;

    private JsonMapper() {
    }

    /** Resultado crudo de /search.json. */
    public static class BusquedaRemota {
        public final int total;
        public final List<Libro> libros;

        BusquedaRemota(int total, List<Libro> libros) {
            this.total = total;
            this.libros = libros;
        }
    }

    // ===================== Open Library =====================

    /**
     * Parsea la respuesta de GET https://openlibrary.org/search.json
     * <pre>{"numFound": 120, "docs": [{"key": "/works/OL..W", "title": "...", "author_name": [...],
     *   "first_publish_year": 1967, "cover_i": 12627383, "number_of_pages_median": 417}]}</pre>
     *
     * @throws JSONException si la respuesta no trae el arreglo "docs" (respuesta inválida).
     */
    public static BusquedaRemota parsearBusqueda(JSONObject json) throws JSONException {
        JSONArray docs = json.optJSONArray("docs");
        if (docs == null) {
            throw new JSONException("La respuesta no contiene el arreglo 'docs'");
        }
        List<Libro> libros = new ArrayList<>();
        for (int i = 0; i < docs.length(); i++) {
            JSONObject doc = docs.optJSONObject(i);
            if (doc == null) continue;

            String key = texto(doc, "key");
            String titulo = texto(doc, "title");
            if (key == null || titulo == null) continue; // registro incompleto: se descarta

            Libro l = new Libro();
            l.setOlKey(key);
            l.setTitulo(titulo);
            l.setAutor(unirAutores(doc.optJSONArray("author_name")));
            l.setAnio(Math.max(0, doc.optInt("first_publish_year", 0)));
            l.setPaginas(Math.max(0, doc.optInt("number_of_pages_median", 0)));
            l.setPortadaId(Math.max(0, doc.optLong("cover_i", 0)));
            l.setOrigen(Libro.ORIGEN_API);
            libros.add(l);
        }
        int total = json.optInt("numFound", json.optInt("num_found", libros.size()));
        return new BusquedaRemota(total, libros);
    }

    /**
     * Parsea GET https://openlibrary.org/works/{id}.json.
     * "description" puede ser texto o un objeto {"type": "/type/text", "value": "..."}.
     */
    public static DetalleObra parsearDetalleObra(JSONObject json) {
        String descripcion = null;
        Object d = json.opt("description");
        if (d instanceof JSONObject) {
            descripcion = texto((JSONObject) d, "value");
        } else if (d instanceof String) {
            descripcion = (String) d;
        }

        Set<String> temas = new LinkedHashSet<>();
        JSONArray subjects = json.optJSONArray("subjects");
        if (subjects != null) {
            for (int i = 0; i < subjects.length() && temas.size() < MAX_TEMAS; i++) {
                String t = subjects.optString(i, "").trim();
                if (!t.isEmpty() && t.length() <= 40) temas.add(t);
            }
        }

        long portada = 0;
        JSONArray covers = json.optJSONArray("covers");
        if (covers != null) {
            for (int i = 0; i < covers.length(); i++) {
                long c = covers.optLong(i, 0);
                if (c > 0) { portada = c; break; } // Open Library usa -1 para "sin portada"
            }
        }
        return new DetalleObra(limpiarDescripcion(descripcion), new ArrayList<>(temas), portada);
    }

    // ===================== Servidor de sincronización =====================

    /** Cuerpo JSON que se envía en POST /libros y PUT /libros/{id}. */
    public static JSONObject libroAJson(Libro l) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("titulo", l.getTitulo());
        o.put("autor", nulo(l.getAutor()));
        o.put("anio", l.getAnio());
        o.put("paginas", l.getPaginas());
        o.put("olKey", nulo(l.getOlKey()));
        o.put("portadaId", l.getPortadaId());
        o.put("descripcion", nulo(l.getDescripcion()));
        o.put("temas", nulo(l.getTemas()));
        o.put("estado", l.getEstado().name());
        o.put("calificacion", (double) l.getCalificacion());
        o.put("resena", nulo(l.getResena()));
        o.put("origen", l.getOrigen());
        o.put("creadoEn", l.getCreadoEn());
        o.put("actualizadoEn", l.getActualizadoEn());
        return o;
    }

    /** Convierte un elemento de GET /libros a Libro. Regresa null si le falta id o título. */
    public static Libro jsonALibro(JSONObject o) {
        String remoteId = texto(o, "id");      // json-server puede usar id numérico o texto
        String titulo = texto(o, "titulo");
        if (remoteId == null || titulo == null) return null;

        Libro l = new Libro();
        l.setRemoteId(remoteId);
        l.setTitulo(titulo);
        l.setAutor(texto(o, "autor"));
        l.setAnio(Math.max(0, o.optInt("anio", 0)));
        l.setPaginas(Math.max(0, o.optInt("paginas", 0)));
        l.setOlKey(texto(o, "olKey"));
        l.setPortadaId(Math.max(0, o.optLong("portadaId", 0)));
        l.setDescripcion(texto(o, "descripcion"));
        l.setTemas(texto(o, "temas"));
        l.setEstado(EstadoLectura.desdeTexto(texto(o, "estado")));
        float cal = (float) o.optDouble("calificacion", 0);
        l.setCalificacion(Float.isNaN(cal) ? 0f : Math.max(0f, Math.min(5f, cal)));
        l.setResena(texto(o, "resena"));
        String origen = texto(o, "origen");
        l.setOrigen(Libro.ORIGEN_API.equals(origen) ? Libro.ORIGEN_API : Libro.ORIGEN_MANUAL);
        l.setCreadoEn(o.optLong("creadoEn", 0));
        l.setActualizadoEn(o.optLong("actualizadoEn", 0));
        l.setSyncEstado(EstadoSync.SINCRONIZADO);
        return l;
    }

    /** Lee el id que asigna el servidor al crear (POST). */
    public static String idCreado(JSONObject respuesta) throws JSONException {
        String id = texto(respuesta, "id");
        if (id == null) throw new JSONException("La respuesta del POST no trae 'id'");
        return id;
    }

    // ===================== Utilidades =====================

    /**
     * Lee un texto opcional. Devuelve null si falta, es null o está vacío.
     * (El optString de Android devuelve la cadena "null" para valores null; aquí se evita.)
     */
    static String texto(JSONObject o, String campo) {
        if (o == null || !o.has(campo) || o.isNull(campo)) return null;
        String s = o.optString(campo, "").trim();
        return s.isEmpty() ? null : s;
    }

    private static Object nulo(String valor) {
        return valor != null ? valor : JSONObject.NULL;
    }

    private static String unirAutores(JSONArray autores) {
        if (autores == null || autores.length() == 0) return null;
        List<String> nombres = new ArrayList<>();
        for (int i = 0; i < autores.length() && nombres.size() < MAX_AUTORES; i++) {
            String n = autores.optString(i, "").trim();
            if (!n.isEmpty()) nombres.add(n);
        }
        if (nombres.isEmpty()) return null;
        String texto = String.join(", ", nombres);
        return autores.length() > MAX_AUTORES ? texto + " y otros" : texto;
    }

    /** Quita la sección de enlaces/notas que Open Library agrega al final de algunas descripciones. */
    static String limpiarDescripcion(String d) {
        if (d == null) return null;
        int corte = d.indexOf("\n----------");
        if (corte < 0) corte = d.indexOf("----------");
        if (corte >= 0) d = d.substring(0, corte);
        d = d.replace("\r\n", "\n").trim();
        return d.isEmpty() ? null : d;
    }
}
