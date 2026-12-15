package com.ss.editor.ui.component.editor.impl;

import static com.ss.rlib.util.ObjectUtils.notNull;
import com.ss.editor.Editor;
import com.ss.editor.FileExtensions;
import com.ss.editor.Messages;
import com.ss.editor.annotation.FXThread;
import com.ss.editor.manager.JavaFXImageManager;
import com.ss.editor.ui.component.editor.EditorDescription;
import com.ss.editor.ui.css.CSSClasses;
import com.ss.editor.ui.event.impl.FileChangedEvent;
import com.ss.rlib.ui.util.FXUtils;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

/**
 * The implementation of the {@link Editor} to view image files.
 *
 * @author JavaSaBr
 */
public class ImageViewerEditor extends AbstractFileEditor<VBox> {

    public static final EditorDescription DESCRIPTION = new EditorDescription(
            "image", Messages.IMAGE_VIEWER_EDITOR_NAME, ImageViewerEditor::new,
            FileExtensions.IMAGE_BMP, FileExtensions.IMAGE_GIF, FileExtensions.IMAGE_JPEG,
            FileExtensions.IMAGE_PNG, FileExtensions.IMAGE_TGA, FileExtensions.IMAGE_JPG,
            FileExtensions.IMAGE_TIFF, FileExtensions.IMAGE_DDS, FileExtensions.IMAGE_HDR);

    private static final JavaFXImageManager JAVA_FX_IMAGE_MANAGER = JavaFXImageManager.getInstance();

    private static final int IMAGE_SIZE = 512;

    /**
     * The image view.
     */
    @Nullable
    private ImageView imageView;

    @NotNull
    @Override
    protected VBox createRoot() {
        return new VBox();
    }

    @Override
    protected void createContent(@NotNull final VBox root) {

        imageView = new ImageView();

        FXUtils.addToPane(imageView, root);
        FXUtils.addClassTo(root, CSSClasses.IMAGE_VIEW_EDITOR_CONTAINER);
    }

    /**
     * @return the image view.
     */
    @NotNull
    private ImageView getImageView() {
        return notNull(imageView);
    }

    @Override
    protected void processChangedFile(@NotNull final FileChangedEvent event) {
        final Path file = event.getFile();
        if (!getEditFile().equals(file)) return;
        showImage(file);
    }

    private void showImage(@NotNull final Path file) {
        JAVA_FX_IMAGE_MANAGER.show(getImageView(), file, IMAGE_SIZE, IMAGE_SIZE);
    }

    @Override
    public void onClosed() {
        JAVA_FX_IMAGE_MANAGER.clear(getImageView());
        super.onClosed();
    }

    @FXThread
    @Override
    public void openFile(@NotNull final Path file) {
        super.openFile(file);
        showImage(file);
    }

    @NotNull
    @Override
    public EditorDescription getDescription() {
        return DESCRIPTION;
    }
}
