package com.proyecto.mibiblioteca.ui.main;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.toolbox.ImageLoader;
import com.android.volley.toolbox.NetworkImageView;
import com.proyecto.mibiblioteca.R;
import com.proyecto.mibiblioteca.model.EstadoSync;
import com.proyecto.mibiblioteca.model.Libro;
import com.proyecto.mibiblioteca.ui.common.EstadoLecturaUi;
import com.proyecto.mibiblioteca.ui.common.Portadas;

/**
 * Adaptador de la lista de la biblioteca. ListAdapter + DiffUtil calculan qué filas cambiaron
 * y animan solo esas (en lugar de notifyDataSetChanged).
 */
public class LibroAdapter extends ListAdapter<Libro, LibroAdapter.LibroViewHolder> {

    public interface AlSeleccionar {
        void onLibroSeleccionado(Libro libro);
    }

    private static final DiffUtil.ItemCallback<Libro> DIFERENCIAS = new DiffUtil.ItemCallback<Libro>() {
        @Override
        public boolean areItemsTheSame(@NonNull Libro a, @NonNull Libro b) {
            return a.getId() == b.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Libro a, @NonNull Libro b) {
            return a.mismoContenido(b);
        }
    };

    private final ImageLoader imageLoader;
    private final AlSeleccionar alSeleccionar;

    public LibroAdapter(ImageLoader imageLoader, AlSeleccionar alSeleccionar) {
        super(DIFERENCIAS);
        this.imageLoader = imageLoader;
        this.alSeleccionar = alSeleccionar;
    }

    public Libro getLibro(int posicion) {
        return getItem(posicion);
    }

    @NonNull
    @Override
    public LibroViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_libro, parent, false);
        return new LibroViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull LibroViewHolder holder, int position) {
        holder.mostrar(getItem(position));
    }

    class LibroViewHolder extends RecyclerView.ViewHolder {
        private final NetworkImageView portada;
        private final TextView titulo;
        private final TextView autor;
        private final TextView etiquetaEstado;
        private final RatingBar calificacion;
        private final ImageView iconoSync;

        LibroViewHolder(View itemView) {
            super(itemView);
            portada = itemView.findViewById(R.id.portada);
            titulo = itemView.findViewById(R.id.titulo);
            autor = itemView.findViewById(R.id.autor);
            etiquetaEstado = itemView.findViewById(R.id.etiqueta_estado);
            calificacion = itemView.findViewById(R.id.calificacion);
            iconoSync = itemView.findViewById(R.id.icono_sync);
            Portadas.configurar(portada);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) alSeleccionar.onLibroSeleccionado(getItem(pos));
            });
        }

        void mostrar(Libro libro) {
            titulo.setText(libro.getTitulo());
            autor.setText(libro.getAutor() != null ? libro.getAutor()
                    : itemView.getContext().getString(R.string.autor_desconocido));
            EstadoLecturaUi.aplicar(etiquetaEstado, libro.getEstado());

            calificacion.setVisibility(libro.getCalificacion() > 0 ? View.VISIBLE : View.GONE);
            calificacion.setRating(libro.getCalificacion());

            boolean pendiente = libro.getSyncEstado() != EstadoSync.SINCRONIZADO;
            iconoSync.setImageResource(pendiente ? R.drawable.ic_cloud_upload : R.drawable.ic_cloud_done);
            ImageViewCompat.setImageTintList(iconoSync, ColorStateList.valueOf(ContextCompat.getColor(
                    itemView.getContext(), pendiente ? R.color.sync_pendiente : R.color.sync_ok)));
            iconoSync.setContentDescription(itemView.getContext().getString(
                    pendiente ? R.string.sync_pendiente : R.string.sync_ok));

            Portadas.cargar(portada, libro, 'M', imageLoader);
        }
    }
}
