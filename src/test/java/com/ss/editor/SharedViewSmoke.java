package com.ss.editor;

import java.io.IOException;
import java.nio.file.Path;
import javafx.embed.swing.SwingFXUtils;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javax.imageio.ImageIO;

/** A JavaFX snapshot is used only as a pixel oracle, outside the normal preview rendering path. */
final class SharedViewSmoke {
    private int step;
    private long readbacks;
    private long deadline;
    private Stage stage;

    boolean advance(EditorViewport main) throws IOException {
        if (step == 0) {
            for (var window : Window.getWindows()) {
                if (window instanceof Stage candidate && candidate.getScene().lookup("#shared-surface") != null) {
                    stage = candidate;
                    readbacks = main.getReadbackCount();
                    deadline = System.nanoTime() + 1_300_000_000L;
                    step++;
                    break;
                }
            }
            return false;
        }
        if (step == 3) {
            if (!main.isEnabled() || main.getReadbackCount() <= readbacks) return false;
            System.out.println("Verified shared GL texture, scene pixels, resize, disposal and viewport resume");
            return true;
        }
        if (System.nanoTime() < deadline) return false;
        if (main.getReadbackCount() != readbacks) throw new AssertionError("Main viewport still transferring");
        var image = stage.getScene().snapshot(null);
        var color = image.getPixelReader().getColor((int) image.getWidth() / 2, (int) image.getHeight() / 2);
        var file = Path.of(System.getProperty("editor.screenshot")).resolveSibling("shared-preview.png");
        ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", file.toFile());
        if (color.getBlue() < .75 || color.getRed() > .25) throw new AssertionError("Shared cube color " + color);
        if (step == 1) {
            stage.setWidth(730);
            deadline = System.nanoTime() + 650_000_000L;
        } else {
            stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
        }
        step++;
        return false;
    }
}
