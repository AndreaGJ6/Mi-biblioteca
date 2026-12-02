package com.proyecto.mibiblioteca.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.proyecto.mibiblioteca.model.DetalleObra;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.EstadoSync;
import com.proyecto.mibiblioteca.model.Libro;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

/**
 * Pruebas del parseo JSON (respuestas reales simplificadas de Open Library y del servidor mock).
 * Ejecutar: botón ▶ junto a la clase, o ./gradlew test
 */
public class JsonMapperTest {

    private static final String BUSQUEDA = "{"
            + "\"numFound\": 1532, \"start\": 0,"
            + "\"docs\": ["
            + "  {\"key\": \"/works/OL274505W\", \"title\": \"Cien años de soledad\","
            + "   \"author_name\": [\"Gabriel García Márquez\"], \"first_publish_year\": 1967,"
            + "   \"cover_i\": 12627383, \"number_of_pages_median\": 417},"
            + "  {\"key\": \"/works/OL1W\", \"title\": \"Antología\","
            + "   \"author_name\": [\"A\", \"B\", \"C\"]},"
            + "  {\"key\": \"/works/OL2W\"},"                       // sin título → se descarta
            + "  {\"title\": \"Sin clave\"},"                       // sin key → se descarta
            + "  {\"key\": \"/works/OL3W\", \"title\": \"  \", \"author_name\": null}"  // título vacío
            + "]}";

    @Test
    public void parsearBusqueda_leeCamposYDescartaIncompletos() throws JSONException {
        JsonMapper.BusquedaRemota r = JsonMapper.parsearBusqueda(new JSONObject(BUSQUEDA));

        assertEquals(1532, r.total);
        assertEquals(2, r.libros.size());

        Libro l = r.libros.get(0);
        assertEquals("/works/OL274505W", l.getOlKey());
        assertEquals("Cien años de soledad", l.getTitulo());
        assertEquals("Gabriel García Márquez", l.getAutor());
        assertEquals(1967, l.getAnio());
        assertEquals(417, l.getPaginas());
        assertEquals(12627383L, l.getPortadaId());
        assertEquals(Libro.ORIGEN_API, l.getOrigen());
    }

    @Test
    public void parsearBusqueda_camposOpcionalesAusentesQuedanEnCero() throws JSONException {
        Libro l = JsonMapper.parsearBusqueda(new JSONObject(BUSQUEDA)).libros.get(1);
        assertEquals("A, B y otros", l.getAutor());
        assertEquals(0, l.getAnio());
        assertEquals(0, l.getPaginas());
        assertEquals(0L, l.getPortadaId());
    }

    @Test
    public void parsearBusqueda_sinDocsEsRespuestaInvalida() {
        try {
            JsonMapper.parsearBusqueda(new JSONObject("{\"error\": \"rate limited\"}"));
            fail("Debió lanzar JSONException");
        } catch (JSONException esperado) {
            assertTrue(esperado.getMessage().contains("docs"));
        }
    }

    @Test
    public void parsearBusqueda_docsVacio() throws JSONException {
        JsonMapper.BusquedaRemota r = JsonMapper.parsearBusqueda(new JSONObject("{\"numFound\":0,\"docs\":[]}"));
        assertEquals(0, r.total);
        assertTrue(r.libros.isEmpty());
    }

    @Test
    public void parsearDetalle_descripcionComoObjetoYPortadaValida() throws JSONException {
        JSONObject json = new JSONObject("{"
                + "\"description\": {\"type\": \"/type/text\", \"value\": \"Una saga familiar.\\n----------\\nFuente: wiki\"},"
                + "\"subjects\": [\"Fiction\", \"Fiction\", \"Magic realism\", \"\"],"
                + "\"covers\": [-1, 8314483, 999]}");
        DetalleObra d = JsonMapper.parsearDetalleObra(json);
        assertEquals("Una saga familiar.", d.getDescripcion());
        assertEquals(2, d.getTemas().size());          // sin duplicados ni vacíos
        assertEquals("Fiction, Magic realism", d.temasComoTexto());
        assertEquals(8314483L, d.getPortadaId());      // se ignora el -1
    }

    @Test
    public void parsearDetalle_descripcionComoTextoOAusente() throws JSONException {
        assertEquals("Texto simple", JsonMapper.parsearDetalleObra(
                new JSONObject("{\"description\": \"Texto simple\"}")).getDescripcion());
        DetalleObra vacio = JsonMapper.parsearDetalleObra(new JSONObject("{\"title\": \"X\"}"));
        assertNull(vacio.getDescripcion());
        assertTrue(vacio.getTemas().isEmpty());
        assertEquals(0L, vacio.getPortadaId());
    }

    @Test
    public void libroAJsonYDeRegreso_conservaDatos() throws JSONException {
        Libro original = new Libro();
        original.setTitulo("El principito");
        original.setAutor(null);                       // debe viajar como null, no como "null"
        original.setAnio(1943);
        original.setEstado(EstadoLectura.LEIDO);
        original.setCalificacion(4.5f);
        original.setOrigen(Libro.ORIGEN_MANUAL);

        JSONObject json = JsonMapper.libroAJson(original);
        assertTrue(json.isNull("autor"));
        json.put("id", 7);                             // el servidor agrega su id (numérico en json-server 0.x)

        Libro copia = JsonMapper.jsonALibro(json);
        assertEquals("7", copia.getRemoteId());
        assertEquals("El principito", copia.getTitulo());
        assertNull(copia.getAutor());
        assertEquals(1943, copia.getAnio());
        assertEquals(EstadoLectura.LEIDO, copia.getEstado());
        assertEquals(4.5f, copia.getCalificacion(), 0.001f);
        assertEquals(EstadoSync.SINCRONIZADO, copia.getSyncEstado());
    }

    @Test
    public void jsonALibro_sinIdOTituloRegresaNull_yAcotaCalificacion() throws JSONException {
        assertNull(JsonMapper.jsonALibro(new JSONObject("{\"titulo\": \"Sin id\"}")));
        assertNull(JsonMapper.jsonALibro(new JSONObject("{\"id\": \"a1b2\"}")));
        Libro l = JsonMapper.jsonALibro(new JSONObject(
                "{\"id\": \"a1b2\", \"titulo\": \"X\", \"calificacion\": 9, \"estado\": \"RARO\"}"));
        assertEquals("a1b2", l.getRemoteId());         // id de texto (json-server 1.x)
        assertEquals(5f, l.getCalificacion(), 0.001f);
        assertEquals(EstadoLectura.POR_LEER, l.getEstado());
    }

    @Test
    public void idCreado_leeIdNumericoOTexto() throws JSONException {
        assertEquals("101", JsonMapper.idCreado(new JSONObject("{\"id\": 101}")));
        assertEquals("f3e9", JsonMapper.idCreado(new JSONObject("{\"id\": \"f3e9\"}")));
        try {
            JsonMapper.idCreado(new JSONObject("{}"));
            fail("Debió lanzar JSONException");
        } catch (JSONException esperado) {
            // ok
        }
    }
}
