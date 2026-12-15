package com.ss.editor.manager;

import com.ss.editor.file.AtomicFiles.Revision;
import com.ss.editor.file.reader.DDSReader;
import com.ss.editor.file.reader.TGAReader;
import com.ss.editor.ui.Icons;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javax.imageio.ImageIO;

import static com.ss.editor.FileExtensions.*;

/** Worker-side decoding with a bounded cache. No disk intermediates or full-resolution FX copies. */
public final class JavaFXImageManager {
    private static final JavaFXImageManager INSTANCE = new JavaFXImageManager();
    private static final System.Logger LOG = System.getLogger(JavaFXImageManager.class.getName());
    private static final Set<String> FX = Set.of(IMAGE_PNG, IMAGE_JPG, IMAGE_JPEG, IMAGE_GIF, IMAGE_BMP);
    private static final Set<String> OTHER = Set.of(IMAGE_TGA, IMAGE_DDS, IMAGE_HDR, IMAGE_TIFF);
    private static final Object REQUEST = new Object();
    private static final long PIXEL_BUDGET = 8L * 1024 * 1024;

    private record Key(Path file, Revision revision, int width, int height) {}

    private final LinkedHashMap<Key, Image> cache = new LinkedHashMap<>(64, .75f, true);
    private long pixels;

    private JavaFXImageManager() {}

    public static JavaFXImageManager getInstance() { return INSTANCE; }

    private static String extension(Path file) {
        String name = file.getFileName().toString();
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isImage(Path file) {
        if (file == null || file.getFileName() == null) return false;
        String extension = extension(file);
        return FX.contains(extension) || OTHER.contains(extension);
    }

    /** Clear any pending request before reusing a cell for a different kind of asset. */
    public void clear(ImageView view) {
        view.getProperties().remove(REQUEST);
        view.setImage(null);
    }

    public void show(ImageView view, Path file, int width, int height) {
        clear(view);
        if (file == null || width < 1 || height < 1) return;
        var task = preview(file, width, height);
        view.getProperties().put(REQUEST, task);
        task.thenAcceptAsync(image -> {
            if (view.getProperties().remove(REQUEST, task)) view.setImage(image == null ? Icons.IMAGE_512 : image);
        }, Platform::runLater);
    }

    public CompletableFuture<Image> preview(Path file, int width, int height) {
        return ExecutorManager.getInstance().supplyAsync(() -> {
            try {
                var key = new Key(file, Revision.read(file), width, height);
                if (!key.revision().exists()) return null;
                synchronized (cache) {
                    var previous = cache.get(key);
                    if (previous != null) return previous;
                }
                Image image = decode(file, width, height);
                if (image != null && !image.isError()) return remember(key, image);
            } catch (IOException | RuntimeException error) {
                LOG.log(System.Logger.Level.WARNING, "Cannot decode preview " + file, error);
            }
            return null;
        });
    }

    private Image remember(Key key, Image image) {
        synchronized (cache) {
            Image previous = cache.putIfAbsent(key, image);
            if (previous != null) return previous;
            pixels += size(image);
            while (pixels > PIXEL_BUDGET || cache.size() > 1024) pixels -= size(cache.pollFirstEntry().getValue());
            return image;
        }
    }

    private static long size(Image image) {
        return (long) image.getWidth() * (long) image.getHeight();
    }

    private static Image decode(Path file, int width, int height) throws IOException {
        String extension = extension(file);
        if (FX.contains(extension)) {
            return new Image(file.toUri().toString(), width, height, true, true);
        }
        BufferedImage original = switch (extension) {
            case IMAGE_DDS -> readDds(Files.readAllBytes(file));
            case IMAGE_TGA -> TGAReader.getImage(Files.readAllBytes(file));
            case IMAGE_TIFF, IMAGE_HDR -> ImageIO.read(file.toFile());
            default -> null;
        };
        if (original == null) return null;
        double scale = Math.min((double) width / original.getWidth(), (double) height / original.getHeight());
        int w = Math.max(1, (int) Math.round(original.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(original.getHeight() * scale));
        var scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        var graphics = scaled.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(original, 0, 0, w, h, null);
        } finally {
            graphics.dispose();
        }
        return SwingFXUtils.toFXImage(scaled, null);
    }

    private static BufferedImage readDds(byte[] content) {
        int[] pixels = DDSReader.read(content, DDSReader.ARGB, 0);
        if (pixels == null) return null;
        int w = DDSReader.getWidth(content);
        int h = DDSReader.getHeight(content);
        var original = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        original.setRGB(0, 0, w, h, pixels, 0, w);
        return original;
    }
}
