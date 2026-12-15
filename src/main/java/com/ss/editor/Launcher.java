package com.ss.editor;

import javafx.application.Application;

/** Keep the entry point separate from Application for classpath distributions. */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        Application.launch(JFXApplication.class, args);
        var app = JFXApplication.getInstance();
        if (app != null && app.getFailure() != null) {
            throw new IllegalStateException("Editor failed", app.getFailure());
        }
    }
}
