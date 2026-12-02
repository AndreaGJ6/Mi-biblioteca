package com.proyecto.mibiblioteca.ui.formulario;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.proyecto.mibiblioteca.ui.formulario.ValidadorLibro.Campo;
import com.proyecto.mibiblioteca.ui.formulario.ValidadorLibro.Problema;

import org.junit.Test;

import java.util.Map;

public class ValidadorLibroTest {

    private static final int ANIO = 2026;

    @Test
    public void datosCompletosValidos() {
        assertTrue(ValidadorLibro.validar("Rayuela", "Julio Cortázar", "1963", "600", "Genial", ANIO).isEmpty());
    }

    @Test
    public void soloTituloEsSuficiente() {
        assertTrue(ValidadorLibro.validar("  Rayuela ", "", "", "", null, ANIO).isEmpty());
    }

    @Test
    public void tituloVacioEsObligatorio() {
        Map<Campo, Problema> e = ValidadorLibro.validar("   ", null, null, null, null, ANIO);
        assertEquals(Problema.OBLIGATORIO, e.get(Campo.TITULO));
    }

    @Test
    public void anioFueraDeRango() {
        assertEquals(Problema.ANIO_INVALIDO, ValidadorLibro.validar("X", "", "0", "", "", ANIO).get(Campo.ANIO));
        assertEquals(Problema.ANIO_INVALIDO, ValidadorLibro.validar("X", "", "2999", "", "", ANIO).get(Campo.ANIO));
        assertEquals(Problema.ANIO_INVALIDO, ValidadorLibro.validar("X", "", "19a3", "", "", ANIO).get(Campo.ANIO));
        assertTrue(ValidadorLibro.validar("X", "", "2027", "", "", ANIO).isEmpty()); // preventa del próximo año
    }

    @Test
    public void paginasInvalidasYTextosLargos() {
        StringBuilder largo = new StringBuilder();
        for (int i = 0; i < ValidadorLibro.MAX_RESENA + 1; i++) largo.append('a');
        Map<Campo, Problema> e = ValidadorLibro.validar("X", "", "", "-5", largo.toString(), ANIO);
        assertEquals(Problema.PAGINAS_INVALIDAS, e.get(Campo.PAGINAS));
        assertEquals(Problema.MUY_LARGO, e.get(Campo.RESENA));
    }

    @Test
    public void numeroOpcional() {
        assertEquals(0, ValidadorLibro.numeroOpcional(""));
        assertEquals(0, ValidadorLibro.numeroOpcional("abc"));
        assertEquals(320, ValidadorLibro.numeroOpcional(" 320 "));
    }
}
