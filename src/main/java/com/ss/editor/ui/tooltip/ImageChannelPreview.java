package com.ss.editor.ui.tooltip;

import com.ss.editor.manager.JavaFXImageManager;
import com.ss.editor.ui.css.CSSClasses;
import java.nio.file.Path;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.GridPane;

/** Decode the channel preview only when the tooltip is opened. */
public final class ImageChannelPreview extends CustomTooltip<GridPane> {
    private Path file;
    private long generation;

    public ImageChannelPreview() {
        setOnShowing(event -> load());
        setOnHidden(event -> generation++);
    }

    @Override
    protected GridPane createRoot() {
        var grid = new GridPane();
        grid.getStyleClass().addAll(CSSClasses.DEF_GRID_PANE, CSSClasses.IMAGE_CHANNEL_PREVIEW);
        for (int i = 0; i < 4; i++) {
            var view = new ImageView();
            view.setFitWidth(120);
            view.setFitHeight(120);
            view.setPreserveRatio(true);
            grid.add(view, i % 2, i / 2);
        }
        return grid;
    }

    public void showImage(Path file) {
        this.file = file;
        generation++;
        getRoot().getChildren().forEach(node -> ((ImageView) node).setImage(null));
        if (isShowing()) load();
    }

    private void load() {
        if (file == null) return;
        long request = ++generation;
        JavaFXImageManager.getInstance().preview(file, 120, 120).thenAcceptAsync(image -> {
            if (request != generation || image == null) return;
            int[] shifts = {16, 8, 0, 24};
            for (int i = 0; i < shifts.length; i++) {
                var view = (ImageView) getRoot().getChildren().get(i);
                view.setImage(channel(image, shifts[i]));
            }
        }, Platform::runLater);
    }

    private static WritableImage channel(Image image, int shift) {
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        var result = new WritableImage(w, h);
        var source = image.getPixelReader();
        var output = result.getPixelWriter();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int intensity = (source.getArgb(x, y) >>> shift) & 255;
                output.setArgb(x, y, 0xff000000 | intensity * 0x010101);
            }
        }
        return result;
    }
}
