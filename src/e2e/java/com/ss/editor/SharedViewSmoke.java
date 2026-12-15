package com.ss.editor;

import java.io.IOException;
import java.nio.file.Path;
import javafx.embed.swing.SwingFXUtils;
import javafx.stage.Stage;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javax.imageio.ImageIO;

/** A JavaFX snapshot is used only as a pixel oracle, outside the normal preview rendering path. */
final class SharedViewSmoke {
    private int step;
    private long readbacks;
    private long deadline;
    private Stage stage;

    boolean advance(EditorViewport main, boolean district) throws IOException {
        if (step == 0) {
            for (var window : Window.getWindows()) {
                if (window instanceof Stage candidate && candidate.getScene().lookup("#shared-surface") != null) {
                    stage = candidate;
                    readbacks = main.getReadbackCount();
                    if (district) ((ToggleButton) stage.getScene().lookup("#shared-orbit")).fire();
                    deadline = System.nanoTime() + (district ? 6_500_000_000L : 1_300_000_000L);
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
        var file = Path.of(System.getProperty("editor.screenshot")).resolveSibling(district ? "shared-district.png" : "shared-preview.png");
        ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", file.toFile());
        if (district) verifyDistrict(image);
        else if (color.getBlue() < .75 || color.getRed() > .25) throw new AssertionError("Shared cube color " + color);
        if (step == 1) {
            stage.setWidth(district ? 980 : 730);
            if (district) stage.setHeight(740);
            deadline = System.nanoTime() + 650_000_000L;
        } else {
            stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
        }
        step++;
        return false;
    }

    private static void verifyDistrict(Image image) {
        int warm = 0;
        var pixels = image.getPixelReader();
        for (int y = 0; y < image.getHeight() - 50; y += 2) {
            for (int x = 0; x < image.getWidth(); x += 2) {
                var facade = pixels.getColor(x, y);
                if (facade.getRed() > .8 && facade.getBlue() < .55) warm++;
            }
        }
        if (warm < 100) throw new AssertionError("Missing district facades");
    }
}
