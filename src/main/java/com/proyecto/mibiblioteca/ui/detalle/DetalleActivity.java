package com.proyecto.mibiblioteca.ui.detalle;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;
import androidx.lifecycle.ViewModelProvider;

import com.android.volley.toolbox.NetworkImageView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.model.DetalleObra;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.ui.common.EstadoLecturaUi;
import com.proyecto.mibiblioteca.ui.common.MensajesError;
import com.proyecto.mibiblioteca.ui.common.Portadas;
import com.proyecto.mibiblioteca.ui.formulario.FormularioActivity;
import com.proyecto.mibiblioteca.util.InsetsUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla de detalle (vertical y horizontal tienen layouts distintos: layout / layout-land).
 */
public class DetalleActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "extra_id";
    private static final String EXTRA_RESULTADO = "extra_resultado";

    public static Intent abrirLocal(Context context, long id) {
        return new Intent(context, DetalleActivity.class).putExtra(EXTRA_ID, id);
    }

    public static Intent abrirResultado(Context context, Libro resultado) {
        return new Intent(context, DetalleActivity.class).putExtra(EXTRA_RESULTADO, resultado);
    }

    private DetalleViewModel viewModel;
    private View raiz;
    private NetworkImageView portada;
    private TextView titulo, autor, info, descripcion, tituloTemas, resena, textoSync, etiquetaEstado;
    private RatingBar calificacion;
    private View tarjetaLectura, progresoDescripcion;
    private MaterialButton botonAgregar, botonEditar, botonReintentar;
    private ChipGroup chipsTemas;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); // dibujar de borde a borde (obligatorio con targetSdk 35)
        setContentView(R.layout.activity_detalle);

        raiz = findViewById(R.id.raiz);
        InsetsUtils.aplicarInsetsSistema(raiz);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        enlazarVistas();
        Portadas.configurar(portada);

        viewModel = new ViewModelProvider(this).get(DetalleViewModel.class);
        Libro resultado = IntentCompat.getSerializableExtra(getIntent(), EXTRA_RESULTADO, Libro.class);
        if (resultado != null) {
            viewModel.iniciarResultado(resultado);
        } else {
            viewModel.iniciarLocal(getIntent().getLongExtra(EXTRA_ID, 0));
        }

        botonAgregar.setOnClickListener(v -> viewModel.agregarABiblioteca());
        botonEditar.setOnClickListener(v ->
                startActivity(FormularioActivity.editar(this, viewModel.getIdLocal())));
        botonReintentar.setOnClickListener(v -> viewModel.reintentarDetalle());

        observar();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        viewModel.recargarSiEsLocal(); // al volver del formulario de edición
    }

    private void enlazarVistas() {
        portada = findViewById(R.id.portada);
        titulo = findViewById(R.id.titulo);
        autor = findViewById(R.id.autor);
        info = findViewById(R.id.info);
        descripcion = findViewById(R.id.descripcion);
        tituloTemas = findViewById(R.id.titulo_temas);
        chipsTemas = findViewById(R.id.chips_temas);
        tarjetaLectura = findViewById(R.id.tarjeta_lectura);
        etiquetaEstado = findViewById(R.id.etiqueta_estado);
        calificacion = findViewById(R.id.calificacion);
        resena = findViewById(R.id.resena);
        textoSync = findViewById(R.id.texto_sync);
        progresoDescripcion = findViewById(R.id.progreso_descripcion);
        botonAgregar = findViewById(R.id.boton_agregar);
        botonEditar = findViewById(R.id.boton_editar);
        botonReintentar = findViewById(R.id.boton_reintentar_descripcion);
    }

    private void observar() {
        viewModel.getLibro().observe(this, this::mostrarLibro);
        viewModel.getDetalle().observe(this, this::mostrarDetalle);
        viewModel.getGuardando().observe(this, guardando -> {
            botonAgregar.setEnabled(!guardando);
            botonEditar.setEnabled(!guardando);
        });
        viewModel.getMensajes().observe(this, evento -> {
            Integer texto = evento.obtenerSiNoManejado();
            if (texto != null) Snackbar.make(raiz, texto, Snackbar.LENGTH_SHORT).show();
        });
        viewModel.getErrores().observe(this, evento -> {
            ErrorApp error = evento.obtenerSiNoManejado();
            if (error != null) Snackbar.make(raiz, MensajesError.corto(this, error), Snackbar.LENGTH_LONG).show();
        });
        viewModel.getCerrar().observe(this, evento -> {
            if (evento.obtenerSiNoManejado() != null) {
                Toast.makeText(this, R.string.libro_eliminado_corto, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void mostrarLibro(Recurso<Libro> recurso) {
        if (recurso.estado == Recurso.Estado.ERROR && recurso.datos == null) {
            // El libro ya no existe (ej. se eliminó): se informa y se cierra.
            Toast.makeText(this, MensajesError.corto(this, recurso.error), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        Libro l = recurso.datos;
        if (l == null) return; // cargando por primera vez

        titulo.setText(l.getTitulo());
        autor.setText(l.getAutor() != null ? l.getAutor() : getString(R.string.autor_desconocido));
        String datos = textoInfo(l);
        info.setText(datos);
        info.setVisibility(datos.isEmpty() ? View.GONE : View.VISIBLE);
        Portadas.cargar(portada, l, 'L', VolleyClient.getInstance(this).getImageLoader());

        boolean local = viewModel.esLocal();
        botonAgregar.setVisibility(local ? View.GONE : View.VISIBLE);
        botonEditar.setVisibility(local ? View.VISIBLE : View.GONE);
        tarjetaLectura.setVisibility(local ? View.VISIBLE : View.GONE);
        if (local) {
            EstadoLecturaUi.aplicar(etiquetaEstado, l.getEstado());
            calificacion.setRating(l.getCalificacion());
            calificacion.setVisibility(l.getCalificacion() > 0 ? View.VISIBLE : View.GONE);
            boolean tieneResena = l.getResena() != null && !l.getResena().trim().isEmpty();
            resena.setText(tieneResena ? l.getResena() : getString(R.string.sin_resena));
            textoSync.setText(viewModel.textoSync(l));
        }
        invalidateOptionsMenu();
    }

    private void mostrarDetalle(Recurso<DetalleObra> recurso) {
        progresoDescripcion.setVisibility(recurso.estado == Recurso.Estado.CARGANDO ? View.VISIBLE : View.GONE);
        botonReintentar.setVisibility(recurso.estado == Recurso.Estado.ERROR ? View.VISIBLE : View.GONE);

        switch (recurso.estado) {
            case CARGANDO:
                descripcion.setText(R.string.cargando_descripcion);
                mostrarTemas(new ArrayList<>());
                break;
            case EXITO:
                DetalleObra d = recurso.datos;
                descripcion.setText(d.getDescripcion() != null ? d.getDescripcion()
                        : getString(R.string.sin_descripcion));
                mostrarTemas(d.getTemas());
                break;
            case ERROR:
                descripcion.setText(getString(R.string.error_descripcion, MensajesError.titulo(this, recurso.error)));
                mostrarTemas(new ArrayList<>());
                break;
        }
    }

    private void mostrarTemas(List<String> temas) {
        chipsTemas.removeAllViews();
        for (String tema : temas) {
            Chip chip = new Chip(this);
            chip.setText(tema);
            chip.setClickable(false);
            chip.setFocusable(false);
            chipsTemas.addView(chip);
        }
        int visibilidad = temas.isEmpty() ? View.GONE : View.VISIBLE;
        tituloTemas.setVisibility(visibilidad);
        chipsTemas.setVisibility(visibilidad);
    }

    private String textoInfo(Libro l) {
        List<String> partes = new ArrayList<>();
        if (l.getAnio() > 0) partes.add(getString(R.string.publicado_en, l.getAnio()));
        if (l.getPaginas() > 0) partes.add(getString(R.string.paginas_formato, l.getPaginas()));
        partes.add(getString(Libro.ORIGEN_API.equals(l.getOrigen())
                ? R.string.origen_api : R.string.origen_manual));
        return String.join(" · ", partes);
    }

    private void confirmarEliminar() {
        Recurso<Libro> actual = viewModel.getLibro().getValue();
        String nombre = actual != null && actual.datos != null ? actual.datos.getTitulo() : "";
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirmar_eliminar_titulo)
                .setMessage(getString(R.string.confirmar_eliminar_mensaje, nombre))
                .setNegativeButton(R.string.accion_cancelar, null)
                .setPositiveButton(R.string.accion_eliminar, (dialogo, cual) -> viewModel.eliminar())
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detalle, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.accion_eliminar).setVisible(viewModel.esLocal());
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.accion_eliminar) {
            confirmarEliminar();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
