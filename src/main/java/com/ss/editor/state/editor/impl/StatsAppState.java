package com.ss.editor.state.editor.impl;

import com.jme3.app.Application;
import com.jme3.app.state.AbstractAppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.renderer.Statistics;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.state.editor.EditorAppState;
import com.ss.editor.ui.css.CSSClasses;
import com.ss.editor.ui.css.CSSIds;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;

/** jME owns the counters. FX owns the panel, even when its tab is detached. */
public final class StatsAppState extends AbstractAppState implements EditorAppState {
    private final GridPane panel = new GridPane();
    private Label[] values;
    private Statistics counters;
    private boolean previousEnabled;
    private int frames;
    private float elapsed;
    private int[] data;

    public StatsAppState(Pane parent) {
        panel.setId(CSSIds.STATS_APP_STATE_STATS_CONTAINER);
        panel.setVisible(false);
        panel.managedProperty().bind(panel.visibleProperty());
        parent.getChildren().add(panel);
        setEnabled(false);
    }

    public void show(boolean visible) {
        panel.setVisible(visible);
        ExecutorManager.getInstance().addEditorThreadTask(() -> {
            setEnabled(visible);
            if (counters != null) counters.setEnabled(visible || previousEnabled);
            resetInterval();
        });
    }

    @Override
    public void initialize(AppStateManager manager, Application application) {
        super.initialize(manager, application);
        counters = application.getRenderer().getStatistics();
        previousEnabled = counters.isEnabled();
        counters.setEnabled(isEnabled() || previousEnabled);
        String[] labels = counters.getLabels();
        data = new int[labels.length];
        resetInterval();
        Platform.runLater(() -> buildRows(labels));
    }

    private void buildRows(String[] labels) {
        if (values != null) return;
        values = new Label[labels.length + 1];
        for (int i = 0; i < values.length; i++) {
            var title = new Label(i == labels.length ? "FPS" : labels[i]);
            title.getStyleClass().add(CSSClasses.SPECIAL_FONT_13);
            values[i] = new Label("–");
            values[i].getStyleClass().add(CSSClasses.SPECIAL_FONT_13);
            panel.addRow(i, title, values[i]);
        }
    }

    @Override
    public void update(float tpf) {
        if (!isEnabled()) return;
        frames++;
        elapsed += tpf;
        if (elapsed < 1) return;
        int fps = Math.round(frames / elapsed);
        resetInterval();
        counters.getData(data);
        int[] snapshot = data.clone();
        Platform.runLater(() -> {
            if (!panel.isVisible()) return;
            for (int i = 0; i < snapshot.length; i++) values[i].setText(Integer.toString(snapshot[i]));
            values[snapshot.length].setText(Integer.toString(fps));
        });
    }

    private void resetInterval() {
        frames = 0;
        elapsed = 0;
    }

    @Override
    public void cleanup() {
        counters.setEnabled(previousEnabled);
        counters = null;
        super.cleanup();
    }
}
