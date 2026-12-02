package com.proyecto.mibiblioteca.ui.buscar;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.toolbox.ImageLoader;
import com.android.volley.toolbox.NetworkImageView;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.ui.common.Portadas;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Adaptador de resultados de Open Library (o de la caché local).
 */
public class ResultadoAdapter extends ListAdapter<Libro, ResultadoAdapter.ResultadoViewHolder> {

    public interface AlSeleccionar {
        void onResultadoSeleccionado(Libro libro);
    }

    private static final DiffUtil.ItemCallback<Libro> DIFERENCIAS = new DiffUtil.ItemCallback<Libro>() {
        @Override
        public boolean areItemsTheSame(@NonNull Libro a, @NonNull Libro b) {
            return Objects.equals(a.getOlKey(), b.getOlKey());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Libro a, @NonNull Libro b) {
            return a.mismoContenido(b);
        }
    };

    private final ImageLoader imageLoader;
    private final AlSeleccionar alSeleccionar;

    public ResultadoAdapter(ImageLoader imageLoader, AlSeleccionar alSeleccionar) {
        super(DIFERENCIAS);
        this.imageLoader = imageLoader;
        this.alSeleccionar = alSeleccionar;
    }

    @NonNull
    @Override
    public ResultadoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_resultado, parent, false);
        return new ResultadoViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ResultadoViewHolder holder, int position) {
        holder.mostrar(getItem(position));
    }

    class ResultadoViewHolder extends RecyclerView.ViewHolder {
        private final NetworkImageView portada;
        private final TextView titulo;
        private final TextView autor;
        private final TextView info;
        private final TextView marcaBiblioteca;

        ResultadoViewHolder(View itemView) {
            super(itemView);
            portada = itemView.findViewById(R.id.portada);
            titulo = itemView.findViewById(R.id.titulo);
            autor = itemView.findViewById(R.id.autor);
            info = itemView.findViewById(R.id.info);
            marcaBiblioteca = itemView.findViewById(R.id.marca_biblioteca);
            Portadas.configurar(portada);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) alSeleccionar.onResultadoSeleccionado(getItem(pos));
            });
        }

        void mostrar(Libro libro) {
            titulo.setText(libro.getTitulo());
            autor.setText(libro.getAutor() != null ? libro.getAutor()
                    : itemView.getContext().getString(R.string.autor_desconocido));
            String datos = textoInfo(itemView, libro);
            info.setText(datos);
            info.setVisibility(datos.isEmpty() ? View.GONE : View.VISIBLE);
            marcaBiblioteca.setVisibility(libro.isEnBiblioteca() ? View.VISIBLE : View.GONE);
            Portadas.cargar(portada, libro, 'M', imageLoader);
        }
    }

    /** "1967 · 417 págs." (omite los datos desconocidos). */
    static String textoInfo(View vista, Libro libro) {
        List<String> partes = new ArrayList<>();
        if (libro.getAnio() > 0) partes.add(String.valueOf(libro.getAnio()));
        if (libro.getPaginas() > 0) {
            partes.add(vista.getContext().getString(R.string.paginas_formato, libro.getPaginas()));
        }
        return String.join(" · ", partes);
    }
}
