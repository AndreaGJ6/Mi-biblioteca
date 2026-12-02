package com.proyecto.mibiblioteca.ui.buscar;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.model.ResultadoBusqueda;
import com.proyecto.mibiblioteca.ui.common.MensajesError;
import com.proyecto.mibiblioteca.ui.common.TextWatcherSimple;
import com.proyecto.mibiblioteca.ui.common.VistaEstado;
import com.proyecto.mibiblioteca.ui.detalle.DetalleActivity;
import com.proyecto.mibiblioteca.util.Formatos;
import com.proyecto.mibiblioteca.util.InsetsUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Consulta remota: busca libros en Open Library con Volley.
 * Muestra historial de búsquedas (SQLite) y, sin conexión, los resultados guardados en caché.
 */
public class BuscarActivity extends AppCompatActivity {

    private BuscarViewModel viewModel;
    private ResultadoAdapter adapter;
    private VistaEstado vistaEstado;
    private TextInputLayout tilBusqueda;
    private TextInputEditText etBusqueda;
    private ChipGroup chipsRecientes;
    private View contenedorRecientes;
    private View bannerCache;
    private TextView textoBanner;
    private TextView textoTotal;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); // dibujar de borde a borde (obligatorio con targetSdk 35)
        setContentView(R.layout.activity_buscar);

        View raiz = findViewById(R.id.raiz);
        InsetsUtils.aplicarInsetsSistema(raiz);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        vistaEstado = new VistaEstado(raiz);
        tilBusqueda = findViewById(R.id.til_busqueda);
        etBusqueda = findViewById(R.id.et_busqueda);
        chipsRecientes = findViewById(R.id.chips_recientes);
        contenedorRecientes = findViewById(R.id.contenedor_recientes);
        bannerCache = findViewById(R.id.banner_cache);
        textoBanner = findViewById(R.id.texto_banner);
        textoTotal = findViewById(R.id.texto_total);

        RecyclerView lista = findViewById(R.id.lista_resultados);
        lista.setLayoutManager(new GridLayoutManager(this, getResources().getInteger(R.integer.columnas_lista)));
        adapter = new ResultadoAdapter(VolleyClient.getInstance(this).getImageLoader(),
                libro -> startActivity(DetalleActivity.abrirResultado(this, libro)));
        lista.setAdapter(adapter);

        configurarCampoBusqueda();
        findViewById(R.id.boton_borrar_historial).setOnClickListener(v -> viewModel.borrarHistorial());
        findViewById(R.id.boton_reintentar_banner).setOnClickListener(v -> viewModel.reintentar());

        viewModel = new ViewModelProvider(this).get(BuscarViewModel.class);
        viewModel.getResultado().observe(this, this::mostrarResultado);
        viewModel.getRecientes().observe(this, this::mostrarRecientes);

        if (viewModel.getResultado().getValue() == null) {
            vistaEstado.mostrarMensaje(R.drawable.ic_search,
                    getString(R.string.buscar_inicio_titulo),
                    getString(R.string.buscar_inicio_mensaje), null, null);
            etBusqueda.requestFocus();
        }
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        viewModel.refrescarMarcas(); // por si se agregó un libro desde el detalle
    }

    private void configurarCampoBusqueda() {
        etBusqueda.setOnEditorActionListener((v, actionId, evento) -> {
            boolean enter = evento != null && evento.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && evento.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || enter) {
                ejecutarBusqueda();
                return true;
            }
            return false;
        });
        tilBusqueda.setEndIconOnClickListener(v -> ejecutarBusqueda());
        etBusqueda.addTextChangedListener(new TextWatcherSimple() {
            @Override
            public void afterTextChanged(Editable s) {
                if (tilBusqueda.getError() != null) tilBusqueda.setError(null);
            }
        });
    }

    private void ejecutarBusqueda() {
        String texto = BuscarViewModel.normalizar(String.valueOf(etBusqueda.getText()));
        if (texto.length() < BuscarViewModel.MIN_CARACTERES) {
            tilBusqueda.setError(getString(R.string.error_busqueda_corta, BuscarViewModel.MIN_CARACTERES));
            return;
        }
        tilBusqueda.setError(null);
        ocultarTeclado();
        viewModel.buscar(texto);
    }

    private void mostrarResultado(Recurso<ResultadoBusqueda> recurso) {
        switch (recurso.estado) {
            case CARGANDO:
                bannerCache.setVisibility(View.GONE);
                textoTotal.setVisibility(View.GONE);
                adapter.submitList(new ArrayList<>());
                vistaEstado.mostrarCargando(getString(R.string.buscando, viewModel.getUltimoTermino()));
                break;

            case EXITO:
                ResultadoBusqueda r = recurso.datos;
                adapter.submitList(r.getLibros());
                if (r.getLibros().isEmpty()) {
                    textoTotal.setVisibility(View.GONE);
                    vistaEstado.mostrarMensaje(R.drawable.ic_search,
                            getString(R.string.sin_resultados_titulo),
                            getString(R.string.sin_resultados_mensaje, r.getTermino()), null, null);
                } else {
                    vistaEstado.ocultar();
                    textoTotal.setText(getString(R.string.resultados_mostrando,
                            r.getLibros().size(), r.getTotalEncontrados()));
                    textoTotal.setVisibility(View.VISIBLE);
                }
                if (r.isDesdeCache()) {
                    String motivo = r.getErrorRed() != null ? MensajesError.titulo(this, r.getErrorRed()) : "";
                    textoBanner.setText(getString(R.string.banner_cache, motivo,
                            Formatos.haceCuanto(this, r.getFechaCache())));
                    bannerCache.setVisibility(View.VISIBLE);
                } else {
                    bannerCache.setVisibility(View.GONE);
                }
                break;

            case ERROR:
                bannerCache.setVisibility(View.GONE);
                textoTotal.setVisibility(View.GONE);
                adapter.submitList(new ArrayList<>());
                vistaEstado.mostrarError(recurso.error, v -> viewModel.reintentar());
                break;
        }
    }

    private void mostrarRecientes(List<String> terminos) {
        chipsRecientes.removeAllViews();
        for (String termino : terminos) {
            Chip chip = new Chip(this);
            chip.setText(termino);
            chip.setChipIconResource(R.drawable.ic_history);
            chip.setOnClickListener(v -> {
                etBusqueda.setText(termino);
                etBusqueda.setSelection(termino.length());
                ejecutarBusqueda();
            });
            chipsRecientes.addView(chip);
        }
        contenedorRecientes.setVisibility(terminos.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void ocultarTeclado() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etBusqueda.getWindowToken(), 0);
        etBusqueda.clearFocus();
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
