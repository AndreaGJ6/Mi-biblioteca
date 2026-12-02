package com.proyecto.mibiblioteca.ui.formulario;

import java.util.EnumMap;
import java.util.Map;

/**
 * Reglas de validación del formulario. Clase pura de Java (sin Android) → probada en
 * app/src/test/.../ValidadorLibroTest.java.
 */
public final class ValidadorLibro {

    public enum Campo { TITULO, AUTOR, ANIO, PAGINAS, RESENA }

    public enum Problema { OBLIGATORIO, MUY_LARGO, ANIO_INVALIDO, PAGINAS_INVALIDAS }

    public static final int MAX_TITULO = 150;
    public static final int MAX_AUTOR = 100;
    public static final int MAX_RESENA = 500;
    public static final int MAX_PAGINAS = 20000;

    private ValidadorLibro() {
    }

    /**
     * @return mapa campo → problema. Vacío si todo es válido.
     */
    public static Map<Campo, Problema> validar(String titulo, String autor, String anio,
                                               String paginas, String resena, int anioActual) {
        Map<Campo, Problema> errores = new EnumMap<>(Campo.class);

        String t = limpiar(titulo);
        if (t.isEmpty()) errores.put(Campo.TITULO, Problema.OBLIGATORIO);
        else if (t.length() > MAX_TITULO) errores.put(Campo.TITULO, Problema.MUY_LARGO);

        if (limpiar(autor).length() > MAX_AUTOR) errores.put(Campo.AUTOR, Problema.MUY_LARGO);

        String a = limpiar(anio);
        if (!a.isEmpty()) {
            Integer valor = entero(a);
            if (valor == null || valor < 1 || valor > anioActual + 1) {
                errores.put(Campo.ANIO, Problema.ANIO_INVALIDO);
            }
        }

        String p = limpiar(paginas);
        if (!p.isEmpty()) {
            Integer valor = entero(p);
            if (valor == null || valor < 1 || valor > MAX_PAGINAS) {
                errores.put(Campo.PAGINAS, Problema.PAGINAS_INVALIDAS);
            }
        }

        if (limpiar(resena).length() > MAX_RESENA) errores.put(Campo.RESENA, Problema.MUY_LARGO);
        return errores;
    }

    /** Convierte un campo numérico opcional; vacío o inválido → 0. */
    public static int numeroOpcional(String texto) {
        Integer v = entero(limpiar(texto));
        return v != null && v > 0 ? v : 0;
    }

    public static String limpiar(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private static Integer entero(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
