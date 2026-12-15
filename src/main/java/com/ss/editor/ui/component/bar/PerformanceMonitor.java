package com.ss.editor.ui.component.bar;

import com.ss.editor.JFXApplication;
import java.util.Locale;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Passive display. A running AnimationTimer would itself force extra JavaFX pulses. */
public final class PerformanceMonitor extends Label {
    private final Timeline refresh = new Timeline(new KeyFrame(Duration.seconds(1), event -> update()));

    public PerformanceMonitor() {
        setId("performance-monitor");
        setMouseTransparent(true);
        setVisible(false);
        setStyle("-fx-background-color: rgba(20,25,34,.91); -fx-text-fill: #cce5ff; "
                + "-fx-font-family: monospace; -fx-padding: 9 14; -fx-background-radius: 5;");
        StackPane.setAlignment(this, Pos.BOTTOM_CENTER);
        StackPane.setMargin(this, new Insets(0, 0, 40, 0));
        refresh.setCycleCount(Timeline.INDEFINITE);
    }

    public void toggle() {
        boolean show = !isVisible();
        JFXApplication.getInstance().getSceneProcessor().monitor(show);
        setVisible(show);
        if (show) {
            update();
            refresh.playFromStart();
        } else {
            refresh.stop();
        }
    }

    private void update() {
        var viewport = JFXApplication.getInstance().getSceneProcessor();
        var sample = viewport.sample();
        if (!viewport.isEnabled()) setText("Viewport idle");
        else if (sample == null) setText("Measuring viewport…");
        else setText(String.format(Locale.ROOT, "jME %.0f fps    p95 %.1f ms    %s → FX %.0f/s    %.1f MiB/s",
                sample.framesPerSecond(), sample.p95Millis(), sample.asynchronous() ? "PBO" : "Sync",
                sample.readbacksPerSecond(), sample.mebibytesPerSecond()));
    }
}
