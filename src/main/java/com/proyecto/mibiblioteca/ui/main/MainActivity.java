package com.proyecto.mibiblioteca.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.data.remote.VolleyClient;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.EstadoLectura;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.model.Recurso;
import com.proyecto.mibiblioteca.ui.buscar.BuscarActivity;
import com.proyecto.mibiblioteca.ui.common.EstadoLecturaUi;
import com.proyecto.mibiblioteca.ui.common.MensajesError;
import com.proyecto.mibiblioteca.ui.common.VistaEstado;
import com.proyecto.mibiblioteca.ui.detalle.DetalleActivity;
import com.proyecto.mibiblioteca.ui.formulario.FormularioActivity;
import com.proyecto.mibiblioteca.ui.sync.SyncActivity;
import com.proyecto.mibiblioteca.util.InsetsUtils;

import java.util.List;
import java.util.Map;

/**
 * Pantalla principal: listado de "Mi biblioteca" (datos de SQLite).
 * Filtros por estado, deslizar para eliminar (con deshacer) y botón para agregar manualmente.
 */
public class MainActivity extends AppCompatActivity {

    private BibliotecaViewModel viewModel;
    private LibroAdapter adapter;
    private VistaEstado vistaEstado;
    private View raiz;
    private MaterialToolbar toolbar;
    private ChipGroup chipsFiltro;
    private ExtendedFloatingActionButton fabAgregar;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); // dibujar de borde a borde (obligatorio con targetSdk 35)
        setContentView(R.layout.activity_main);

        raiz = findViewById(R.id.raiz);
        InsetsUtils.aplicarInsetsSistema(raiz);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        vistaEstado = new VistaEstado(raiz);
        chipsFiltro = findViewById(R.id.chips_filtro);
        fabAgregar = findViewById(R.id.fab_agregar);
        fabAgregar.setOnClickListener(v -> startActivity(FormularioActivity.nuevo(this)));

        configurarLista();
        chipsFiltro.setOnCheckedStateChangeListener((grupo, ids) ->
                viewModel.setFiltro(filtroDeChip(ids.isEmpty() ? R.id.chip_todos : ids.get(0))));

        viewModel = new ViewModelProvider(this).get(BibliotecaViewModel.class);
        viewModel.getLibros().observe(this, this::mostrarLibros);
        viewModel.getConteos().observe(this, this::mostrarConteos);
        viewModel.getLibroEliminado().observe(this, evento -> {
            Libro respaldo = evento.obtenerSiNoManejado();
            if (respaldo != null) ofrecerDeshacer(respaldo);
        });
        viewModel.getErrores().observe(this, evento -> {
            ErrorApp error = evento.obtenerSiNoManejado();
            if (error != null) mostrarSnackbar(MensajesError.corto(this, error));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Se recarga al volver del formulario/detalle/sincronización para reflejar cambios.
        EstadoLectura filtroVisible = filtroDeChip(chipsFiltro.getCheckedChipId());
        if (filtroVisible != viewModel.getFiltro()) viewModel.setFiltro(filtroVisible);
        else viewModel.cargar();
    }

    private void configurarLista() {
        RecyclerView lista = findViewById(R.id.lista_libros);
        lista.setLayoutManager(new GridLayoutManager(this, getResources().getInteger(R.integer.columnas_lista)));
        adapter = new LibroAdapter(VolleyClient.getInstance(this).getImageLoader(),
                libro -> startActivity(DetalleActivity.abrirLocal(this, libro.getId())));
        lista.setAdapter(adapter);

        // El FAB se encoge al desplazarse hacia abajo para no tapar contenido.
        lista.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 8 && fabAgregar.isExtended()) fabAgregar.shrink();
                else if (dy < -8 && !fabAgregar.isExtended()) fabAgregar.extend();
            }
        });

        // Deslizar a la izquierda o derecha para eliminar.
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder destino) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direccion) {
                int pos = vh.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) viewModel.eliminar(adapter.getLibro(pos));
            }
        }).attachToRecyclerView(lista);
    }

    private void mostrarLibros(Recurso<List<Libro>> recurso) {
        List<Libro> datos = recurso.datos;
        switch (recurso.estado) {
            case CARGANDO:
                if (datos == null) vistaEstado.mostrarCargando(getString(R.string.cargando_biblioteca));
                break;
            case EXITO:
                adapter.submitList(datos);
                if (datos.isEmpty()) mostrarVacio();
                else vistaEstado.ocultar();
                break;
            case ERROR:
                if (datos != null) {
                    adapter.submitList(datos);
                    mostrarSnackbar(MensajesError.corto(this, recurso.error));
                } else {
                    vistaEstado.mostrarError(recurso.error, v -> viewModel.cargar());
                }
                break;
        }
    }

    private void mostrarVacio() {
        EstadoLectura filtro = viewModel.getFiltro();
        if (filtro == null) {
            vistaEstado.mostrarMensaje(R.drawable.ic_menu_book,
                    getString(R.string.biblioteca_vacia_titulo),
                    getString(R.string.biblioteca_vacia_mensaje),
                    getString(R.string.accion_buscar_libros),
                    v -> startActivity(new Intent(this, BuscarActivity.class)));
        } else {
            vistaEstado.mostrarMensaje(R.drawable.ic_menu_book,
                    getString(R.string.filtro_vacio_titulo, getString(EstadoLecturaUi.etiqueta(filtro))),
                    getString(R.string.filtro_vacio_mensaje), null, null);
        }
    }

    private void mostrarConteos(Map<EstadoLectura, Integer> conteos) {
        int total = 0;
        for (Integer n : conteos.values()) total += n;
        ponerTextoChip(R.id.chip_todos, getString(R.string.filtro_todos), total);
        ponerTextoChip(R.id.chip_por_leer, getString(R.string.estado_por_leer), valor(conteos, EstadoLectura.POR_LEER));
        ponerTextoChip(R.id.chip_leyendo, getString(R.string.estado_leyendo), valor(conteos, EstadoLectura.LEYENDO));
        ponerTextoChip(R.id.chip_leido, getString(R.string.estado_leido), valor(conteos, EstadoLectura.LEIDO));
        toolbar.setSubtitle(getResources().getQuantityString(R.plurals.libros_total, total, total));
    }

    private void ponerTextoChip(int idChip, String etiqueta, int cantidad) {
        Chip chip = findViewById(idChip);
        chip.setText(getString(R.string.filtro_con_conteo, etiqueta, cantidad));
    }

    private static int valor(Map<EstadoLectura, Integer> conteos, EstadoLectura estado) {
        Integer n = conteos.get(estado);
        return n != null ? n : 0;
    }

    private void ofrecerDeshacer(Libro respaldo) {
        Snackbar.make(raiz, getString(R.string.libro_eliminado, respaldo.getTitulo()), Snackbar.LENGTH_LONG)
                .setAction(R.string.accion_deshacer, v -> viewModel.deshacerEliminacion(respaldo))
                .setAnchorView(fabAgregar)
                .show();
    }

    private void mostrarSnackbar(String texto) {
        Snackbar.make(raiz, texto, Snackbar.LENGTH_LONG).setAnchorView(fabAgregar).show();
    }

    @Nullable
    private static EstadoLectura filtroDeChip(int idChip) {
        // Los R.id no son constantes finales (AGP 8), por eso se usa if/else en lugar de switch.
        if (idChip == R.id.chip_por_leer) return EstadoLectura.POR_LEER;
        if (idChip == R.id.chip_leyendo) return EstadoLectura.LEYENDO;
        if (idChip == R.id.chip_leido) return EstadoLectura.LEIDO;
        return null;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.accion_buscar) {
            startActivity(new Intent(this, BuscarActivity.class));
            return true;
        }
        if (id == R.id.accion_sincronizar) {
            startActivity(new Intent(this, SyncActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
