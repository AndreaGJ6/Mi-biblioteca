package com.proyecto.mibiblioteca.ui.common;

import android.text.Editable;
import android.text.TextWatcher;

/**
 * TextWatcher con métodos vacíos por defecto: solo se sobrescribe afterTextChanged.
 */
public abstract class TextWatcherSimple implements TextWatcher {

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public abstract void afterTextChanged(Editable s);
}
