package com.proyecto.mibiblioteca.ui.sync;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.proyecto.mibiblioteca.data.CallbackResultado;
import com.proyecto.mibiblioteca.data.Injector;
import com.proyecto.mibiblioteca.data.repository.SyncRepository;
import com.proyecto.mibiblioteca.model.ErrorApp;
import com.proyecto.mibiblioteca.model.ReporteSync;
import com.proyecto.mibiblioteca.model.ResumenSync;
import com.proyecto.mibiblioteca.util.Evento;

/**
 * ViewModel de sincronización. La operación corre en un hilo de fondo del repositorio;
 * si el usuario rota la pantalla, el progreso y el registro se conservan.
 */
public class SyncViewModel extends AndroidViewModel {

    private final SyncRepository repositorio;

    private final MutableLiveData<ResumenSync> resumen = new MutableLiveData<>();
    private final MutableLiveData<Long> ultimaSync = new MutableLiveData<>();
    private final MutableLiveData<Boolean> enProgreso = new MutableLiveData<>(false);
    private final MutableLiveData<ReporteSync> reporte = new MutableLiveData<>();
    private final MutableLiveData<Evento<ReporteSync>> terminado = new MutableLiveData<>();
    private final MutableLiveData<Evento<ErrorApp>> errores = new MutableLiveData<>();

    public SyncViewModel(@NonNull Application application) {
        super(application);
        repositorio = Injector.sync(application);
    }

    public LiveData<ResumenSync> getResumen() { return resumen; }
    public LiveData<Long> getUltimaSync() { return ultimaSync; }
    public LiveData<Boolean> getEnProgreso() { return enProgreso; }
    public LiveData<ReporteSync> getReporte() { return reporte; }
    public LiveData<Evento<ReporteSync>> getTerminado() { return terminado; }
    public LiveData<Evento<ErrorApp>> getErrores() { return errores; }

    public String getUrlGuardada() {
        return repositorio.getUrlServidor();
    }

    /** Valida y normaliza la URL. Regresa null si no es http(s)://... */
    @Nullable
    public static String normalizarUrl(String texto) {
        if (texto == null) return null;
        String url = texto.trim();
        boolean valida = (url.startsWith("http://") || url.startsWith("https://")) && url.length() > 10
                && !url.contains(" ");
        if (!valida) return null;
        return url.endsWith("/") ? url : url + "/";
    }

    public void cargarResumen() {
        ultimaSync.setValue(repositorio.getUltimaSync());
        repositorio.resumen(new CallbackResultado<ResumenSync>() {
            @Override
            public void onExito(ResumenSync datos) {
                resumen.setValue(datos);
            }

            @Override
            public void onError(ErrorApp error) {
                errores.setValue(new Evento<>(error));
            }
        });
    }

    public void subirCambios(String url) {
        if (Boolean.TRUE.equals(enProgreso.getValue())) return;
        enProgreso.setValue(true);
        repositorio.subirCambios(url, alTerminar());
    }

    public void restaurar(String url) {
        if (Boolean.TRUE.equals(enProgreso.getValue())) return;
        enProgreso.setValue(true);
        repositorio.restaurar(url, alTerminar());
    }

    private CallbackResultado<ReporteSync> alTerminar() {
        return new CallbackResultado<ReporteSync>() {
            @Override
            public void onExito(ReporteSync datos) {
                enProgreso.setValue(false);
                reporte.setValue(datos);
                terminado.setValue(new Evento<>(datos));
                cargarResumen();
            }

            @Override
            public void onError(ErrorApp error) {
                enProgreso.setValue(false);
                errores.setValue(new Evento<>(error));
                cargarResumen();
            }
        };
    }
}
