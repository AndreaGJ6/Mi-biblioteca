package com.proyecto.mibiblioteca.data.remote;

import com.proyecto.mibiblioteca.model.ErrorApp;

/**
 * Excepción que transporta un {@link ErrorApp} en las llamadas síncronas (sincronización).
 */
public class ErrorAppException extends Exception {

    private final ErrorApp error;

    public ErrorAppException(ErrorApp error) {
        super(error.toString());
        this.error = error;
    }

    public ErrorApp getError() {
        return error;
    }
}
