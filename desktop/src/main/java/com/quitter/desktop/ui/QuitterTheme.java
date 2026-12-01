package com.quitter.desktop.ui;

import javafx.scene.Scene;

import java.util.Objects;

public final class QuitterTheme {
    private QuitterTheme() {}

    public static void apply(Scene scene, boolean darkMode) {
        if (scene == null) return;
        scene.getStylesheets().clear();
        String path = darkMode ? "/styles/quitter-dark.css" : "/styles/quitter.css";
        scene.getStylesheets().add(Objects.requireNonNull(QuitterTheme.class.getResource(path)).toExternalForm());
    }
}
