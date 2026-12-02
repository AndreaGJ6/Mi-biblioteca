package com.proyecto.mibiblioteca.ui.formulario;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.ui.common.MensajesError;
import com.proyecto.mibiblioteca.ui.common.TextWatcherSimple;
import com.proyecto.mibiblioteca.util.InsetsUtils;

import java.util.Calendar;
import java.util.Map;

/**
 * Formulario de alta y edición. Valida cada campo y muestra el error debajo del campo.
 */
public class FormularioActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "extra_id";

    public static Intent nuevo(Context context) {
        return new Intent(context, FormularioActivity.class);
    }

    public static Intent editar(Context context, long id) {
        return new Intent(context, FormularioActivity.class).putExtra(EXTRA_ID, id);
    }

    private FormularioViewModel viewModel;
    private TextInputLayout tilTitulo, tilAutor, tilAnio, tilPaginas, tilResena;
    private EditText etTitulo, etAutor, etAnio, etPaginas, etResena;
    private MaterialButtonToggleGroup grupoEstado;
    private RatingBar ratingCalificacion;
    private MaterialButton botonGuardar;
    /** true mientras se llenan campos por código (no cuenta como cambio del usuario). */
    private boolean ignorarCambios;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); // dibujar de borde a borde (obligatorio con targetSdk 35)
        setContentView(R.layout.activity_formulario);
        InsetsUtils.aplicarInsetsSistema(findViewById(R.id.raiz));

        long id = getIntent().getLongExtra(EXTRA_ID, 0);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(id > 0 ? R.string.titulo_editar : R.string.titulo_nuevo);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        enlazarVistas();
        escucharCambios();
        botonGuardar.setOnClickListener(v -> guardar());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (viewModel.hayCambios()) confirmarDescartar();
                else finish();
            }
        });

        viewModel = new ViewModelProvider(this).get(FormularioViewModel.class);
        viewModel.iniciar(id);
        observar();
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        ignorarCambios = true;  // Android restaura el texto de los campos: no es un cambio del usuario
        super.onRestoreInstanceState(savedInstanceState);
        ignorarCambios = false;
    }

    private void enlazarVistas() {
        tilTitulo = findViewById(R.id.til_titulo);
        tilAutor = findViewById(R.id.til_autor);
        tilAnio = findViewById(R.id.til_anio);
        tilPaginas = findViewById(R.id.til_paginas);
        tilResena = findViewById(R.id.til_resena);
        etTitulo = findViewById(R.id.et_titulo);
        etAutor = findViewById(R.id.et_autor);
        etAnio = findViewById(R.id.et_anio);
        etPaginas = findViewById(R.id.et_paginas);
        etResena = findViewById(R.id.et_resena);
        grupoEstado = findViewById(R.id.grupo_estado);
        ratingCalificacion = findViewById(R.id.rating_calificacion);
        botonGuardar = findViewById(R.id.boton_guardar);
    }

    private void escucharCambios() {
        TextInputLayout[] campos = {tilTitulo, tilAutor, tilAnio, tilPaginas, tilResena};
        EditText[] textos = {etTitulo, etAutor, etAnio, etPaginas, etResena};
        for (int i = 0; i < textos.length; i++) {
            TextInputLayout til = campos[i];
            textos[i].addTextChangedListener(new TextWatcherSimple() {
                @Override
                public void afterTextChanged(Editable s) {
                    if (til.getError() != null) til.setError(null);
                    registrarCambio();
                }
            });
        }
        grupoEstado.addOnButtonCheckedListener((grupo, idBoton, marcado) -> registrarCambio());
        ratingCalificacion.setOnRatingBarChangeListener((barra, valor, delUsuario) -> {
            if (delUsuario) registrarCambio();
        });
    }

    private void registrarCambio() {
        if (!ignorarCambios && viewModel != null && viewModel.isFormularioLleno()) viewModel.marcarCambios();
    }

    private void observar() {
        viewModel.getOriginal().observe(this, recurso -> {
            if (recurso.estado == Recurso.Estado.ERROR) {
                Toast.makeText(this, MensajesError.corto(this, recurso.error), Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            if (recurso.estado == Recurso.Estado.EXITO && !viewModel.isFormularioLleno()) {
                if (recurso.datos != null) llenar(recurso.datos);
                viewModel.marcarFormularioLleno();
            }
        });
        viewModel.getGuardando().observe(this, guardando -> {
            botonGuardar.setEnabled(!guardando);
            botonGuardar.setText(guardando ? R.string.guardando : R.string.accion_guardar);
        });
        viewModel.getGuardado().observe(this, evento -> {
            if (evento.obtenerSiNoManejado() != null) {
                Toast.makeText(this, R.string.libro_guardado, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        viewModel.getErrores().observe(this, evento -> {
            ErrorApp error = evento.obtenerSiNoManejado();
            if (error != null) {
                Snackbar.make(botonGuardar, MensajesError.corto(this, error), Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void llenar(Libro l) {
        ignorarCambios = true;
        etTitulo.setText(l.getTitulo());
        etAutor.setText(l.getAutor());
        etAnio.setText(l.getAnio() > 0 ? String.valueOf(l.getAnio()) : "");
        etPaginas.setText(l.getPaginas() > 0 ? String.valueOf(l.getPaginas()) : "");
        etResena.setText(l.getResena());
        grupoEstado.check(botonDeEstado(l.getEstado()));
        ratingCalificacion.setRating(l.getCalificacion());
        ignorarCambios = false;
    }

    private void guardar() {
        String titulo = texto(etTitulo), autor = texto(etAutor), anio = texto(etAnio);
        String paginas = texto(etPaginas), resena = texto(etResena);

        Map<ValidadorLibro.Campo, ValidadorLibro.Problema> errores = ValidadorLibro.validar(
                titulo, autor, anio, paginas, resena, Calendar.getInstance().get(Calendar.YEAR));
        if (!errores.isEmpty()) {
            mostrarErrores(errores);
            return;
        }

        FormularioViewModel.Datos d = new FormularioViewModel.Datos();
        d.titulo = ValidadorLibro.limpiar(titulo);
        d.autor = vacioANull(autor);
        d.anio = ValidadorLibro.numeroOpcional(anio);
        d.paginas = ValidadorLibro.numeroOpcional(paginas);
        d.estado = estadoDeBoton(grupoEstado.getCheckedButtonId());
        d.calificacion = ratingCalificacion.getRating();
        d.resena = vacioANull(resena);
        viewModel.guardar(d);
    }

    private void mostrarErrores(Map<ValidadorLibro.Campo, ValidadorLibro.Problema> errores) {
        TextInputLayout primero = null;
        for (Map.Entry<ValidadorLibro.Campo, ValidadorLibro.Problema> e : errores.entrySet()) {
            TextInputLayout til = campo(e.getKey());
            til.setError(mensaje(e.getKey(), e.getValue()));
            if (primero == null) primero = til;
        }
        if (primero != null && primero.getEditText() != null) primero.getEditText().requestFocus();
    }

    private TextInputLayout campo(ValidadorLibro.Campo c) {
        switch (c) {
            case AUTOR: return tilAutor;
            case ANIO: return tilAnio;
            case PAGINAS: return tilPaginas;
            case RESENA: return tilResena;
            default: return tilTitulo;
        }
    }

    private String mensaje(ValidadorLibro.Campo campo, ValidadorLibro.Problema p) {
        switch (p) {
            case OBLIGATORIO: return getString(R.string.validacion_obligatorio);
            case ANIO_INVALIDO:
                return getString(R.string.validacion_anio, Calendar.getInstance().get(Calendar.YEAR) + 1);
            case PAGINAS_INVALIDAS: return getString(R.string.validacion_paginas, ValidadorLibro.MAX_PAGINAS);
            default:
                int max = campo == ValidadorLibro.Campo.TITULO ? ValidadorLibro.MAX_TITULO
                        : campo == ValidadorLibro.Campo.AUTOR ? ValidadorLibro.MAX_AUTOR
                        : ValidadorLibro.MAX_RESENA;
                return getString(R.string.validacion_largo, max);
        }
    }

    private int botonDeEstado(EstadoLectura estado) {
        switch (estado) {
            case LEYENDO: return R.id.boton_leyendo;
            case LEIDO: return R.id.boton_leido;
            default: return R.id.boton_por_leer;
        }
    }

    private EstadoLectura estadoDeBoton(int idBoton) {
        if (idBoton == R.id.boton_leyendo) return EstadoLectura.LEYENDO;
        if (idBoton == R.id.boton_leido) return EstadoLectura.LEIDO;
        return EstadoLectura.POR_LEER;
    }

    private void confirmarDescartar() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.descartar_titulo)
                .setMessage(R.string.descartar_mensaje)
                .setNegativeButton(R.string.accion_seguir_editando, null)
                .setPositiveButton(R.string.accion_descartar, (d, w) -> finish())
                .show();
    }

    private static String texto(EditText et) {
        return et.getText() != null ? et.getText().toString() : "";
    }

    private static String vacioANull(String s) {
        String t = ValidadorLibro.limpiar(s);
        return t.isEmpty() ? null : t;
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
