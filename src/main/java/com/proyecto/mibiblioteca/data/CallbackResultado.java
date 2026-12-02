package com.proyecto.mibiblioteca.data;

import com.proyecto.mibiblioteca.model.ErrorApp;

/**
 * Respuesta asíncrona de repositorios y APIs. Siempre se invoca en el hilo principal,
 * así el ViewModel puede actualizar su LiveData con setValue().
 */
public interface CallbackResultado<T> {

    void onExito(T datos);

    void onError(ErrorApp error);
}
