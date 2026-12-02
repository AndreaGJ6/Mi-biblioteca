package com.proyecto.mibiblioteca.ui.sync;

import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.ReporteSync;
import com.proyecto.mibiblioteca.model.ResumenSync;
import com.proyecto.mibiblioteca.ui.common.MensajesError;
import com.proyecto.mibiblioteca.ui.common.TextWatcherSimple;
import com.proyecto.mibiblioteca.util.Formatos;
import com.proyecto.mibiblioteca.util.InsetsUtils;

/**
 * Sincronización con el servicio web: sube cambios locales (POST/PUT/DELETE) y restaura
 * el respaldo (GET). Muestra un registro de cada petición como evidencia de la conexión.
 */
public class SyncActivity extends AppCompatActivity {

    private SyncViewModel viewModel;
    private View raiz, progreso;
    private TextView numPendientes, numEliminados, numSincronizados, textoUltimaSync, textoRegistro;
    private TextInputLayout tilUrl;
    private TextInputEditText etUrl;
    private MaterialButton botonSubir, botonRestaurar;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); // dibujar de borde a borde (obligatorio con targetSdk 35)
        setContentView(R.layout.activity_sync);

        raiz = findViewById(R.id.raiz);
        InsetsUtils.aplicarInsetsSistema(raiz);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        progreso = findViewById(R.id.progreso_sync);
        numPendientes = findViewById(R.id.num_pendientes);
        numEliminados = findViewById(R.id.num_eliminados);
        numSincronizados = findViewById(R.id.num_sincronizados);
        textoUltimaSync = findViewById(R.id.texto_ultima_sync);
        textoRegistro = findViewById(R.id.texto_registro);
        tilUrl = findViewById(R.id.til_url);
        etUrl = findViewById(R.id.et_url);
        botonSubir = findViewById(R.id.boton_subir);
        botonRestaurar = findViewById(R.id.boton_restaurar);

        viewModel = new ViewModelProvider(this).get(SyncViewModel.class);
        if (savedInstanceState == null) etUrl.setText(viewModel.getUrlGuardada());
        etUrl.addTextChangedListener(new TextWatcherSimple() {
            @Override
            public void afterTextChanged(Editable s) {
                if (tilUrl.getError() != null) tilUrl.setError(null);
            }
        });

        botonSubir.setOnClickListener(v -> {
            String url = urlValida();
            if (url != null) viewModel.subirCambios(url);
        });
        botonRestaurar.setOnClickListener(v -> {
            String url = urlValida();
            if (url != null) viewModel.restaurar(url);
        });

        observar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.cargarResumen();
    }

    private void observar() {
        viewModel.getResumen().observe(this, this::mostrarResumen);
        viewModel.getUltimaSync().observe(this, fecha -> textoUltimaSync.setText(fecha != null && fecha > 0
                ? getString(R.string.ultima_sync, Formatos.haceCuanto(this, fecha))
                : getString(R.string.ultima_sync_nunca)));
        viewModel.getEnProgreso().observe(this, activo -> {
            progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
            botonSubir.setEnabled(!activo);
            botonRestaurar.setEnabled(!activo);
            tilUrl.setEnabled(!activo);
        });
        viewModel.getReporte().observe(this, this::mostrarRegistro);
        viewModel.getTerminado().observe(this, evento -> {
            ReporteSync r = evento.obtenerSiNoManejado();
            if (r != null) Snackbar.make(raiz, resumenDe(r), Snackbar.LENGTH_LONG).show();
        });
        viewModel.getErrores().observe(this, evento -> {
            ErrorApp error = evento.obtenerSiNoManejado();
            if (error != null) Snackbar.make(raiz, MensajesError.corto(this, error), Snackbar.LENGTH_LONG).show();
        });
    }

    @Nullable
    private String urlValida() {
        String url = SyncViewModel.normalizarUrl(String.valueOf(etUrl.getText()));
        if (url == null) {
            tilUrl.setError(getString(R.string.error_url));
            return null;
        }
        return url;
    }

    private void mostrarResumen(ResumenSync r) {
        numPendientes.setText(String.valueOf(r.pendientes));
        numEliminados.setText(String.valueOf(r.eliminados));
        numSincronizados.setText(String.valueOf(r.sincronizados));
        botonSubir.setText(r.totalPorSubir() > 0
                ? getString(R.string.accion_subir_con_conteo, r.totalPorSubir())
                : getString(R.string.accion_subir));
    }

    /** Una línea por petición: ✓/✗ MÉTODO ruta → código · detalle */
    private void mostrarRegistro(ReporteSync r) {
        StringBuilder sb = new StringBuilder();
        if (r.getEntradas().isEmpty()) {
            sb.append(getString(R.string.registro_sin_cambios));
        }
        for (ReporteSync.Entrada e : r.getEntradas()) {
            String codigo = e.codigoHttp > 0 ? "HTTP " + e.codigoHttp : getString(R.string.sin_respuesta);
            sb.append(e.exito ? "✓ " : "✗ ")
                    .append(e.metodo).append(' ').append(e.ruta)
                    .append(" → ").append(codigo)
                    .append("\n    ").append(e.detalle).append('\n');
        }
        if (r.getErrorFatal() != null) {
            sb.append('\n').append(getString(R.string.sync_interrumpida,
                    MensajesError.corto(this, r.getErrorFatal())));
        }
        textoRegistro.setText(sb.toString().trim());
    }

    private String resumenDe(ReporteSync r) {
        if (r.getErrorFatal() != null) return MensajesError.corto(this, r.getErrorFatal());
        if (r.esRestauracion()) {
            return getString(R.string.restaurar_resumen,
                    r.getInsertadosLocal(), r.getActualizadosLocal(), r.getOmitidos());
        }
        return getString(R.string.sync_resumen, r.getExitos(), r.getFallos());
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
