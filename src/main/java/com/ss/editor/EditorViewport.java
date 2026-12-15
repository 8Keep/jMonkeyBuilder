package com.ss.editor;

import com.jme3.post.FilterPostProcessor;
import com.jme3.renderer.ViewPort;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.model.ViewportMetrics;
import io.tlf.jme.jfx.injfx.JmeOffscreenSurfaceContext;
import io.tlf.jme.jfx.injfx.processor.PixelBufferProcessor;
import javafx.scene.image.ImageView;

import static com.jme3.texture.FrameBuffer.FrameBufferTarget.newTarget;

/** FX publishes only the latest size. The jME thread owns all framebuffer and readback state. */
public final class EditorViewport {
    private record Size(int width, int height, int angle) {}

    private final ImageView image;
    private final ViewPort view;
    private final Editor editor;
    private final FilterPostProcessor filters;
    private final PixelBufferProcessor transfer;
    private volatile Size requested;
    private volatile boolean enabled;
    private volatile boolean suspended;
    private Size applied;
    private volatile boolean usingPbo;
    private final boolean mapped;
    private FrameBuffer output;
    private volatile ViewportMetrics metrics;

    public void setDeliveryRate(int framesPerSecond) {
        transfer.setTargetFrameRate(framesPerSecond);
    }

    public void monitor(boolean enabled) {
        metrics = enabled ? new ViewportMetrics() : null;
    }

    public ViewportMetrics.Sample sample() {
        var meter = metrics;
        return meter == null ? null : meter.latest();
    }

    public EditorViewport(ImageView image, Editor editor, ViewPort view, boolean primary) {
        this.image = image;
        this.editor = editor;
        this.view = view;
        filters = primary ? editor.getPostProcessor() : null;
        // Both viewports are closed by Editor.destroy on the render thread before context teardown.
        mapped = Boolean.getBoolean("editor.mappedPbo") && !Boolean.getBoolean("editor.syncReadback");
        var readback = Boolean.getBoolean("editor.syncReadback") ? PixelBufferProcessor.Readback.SYNCHRONOUS
                : mapped ? PixelBufferProcessor.Readback.PREFER_MAPPED_PBO : PixelBufferProcessor.Readback.PREFER_PBO;
        transfer = new PixelBufferProcessor(image, PixelBufferProcessor.Mode.CONTINUOUS, readback);
        if (primary) {
            image.fitWidthProperty().addListener(observable -> reshape());
            image.fitHeightProperty().addListener(observable -> reshape());
        }
        reshape();
    }

    public void reshape() {
        requested = new Size((int) Math.round(image.getFitWidth()), (int) Math.round(image.getFitHeight()),
                EditorConfig.getInstance().getCameraAngle());
    }

    public void setEnabled(boolean value) {
        enabled = value;
        if (metrics != null) metrics = new ViewportMetrics();
    }

    public void suspend(boolean suspended) {
        this.suspended = suspended;
        if (metrics != null) metrics = new ViewportMetrics();
    }

    public boolean isEnabled() {
        return enabled && !suspended;
    }

    public boolean isUsingPbo() {
        return usingPbo;
    }

    public String transferName() {
        return usingPbo ? (mapped ? "Mapped PBO" : "PBO") : "Sync";
    }

    public long getReadbackCount() {
        return transfer.getReadbackCount();
    }

    void prepareFrame() {
        var size = requested;
        view.setEnabled(isEnabled() && size.width > 0 && size.height > 0);
        if (!view.isEnabled() || size.equals(applied)) return;

        // Filters cache their final output at initialization. Release it before swapping targets.
        if (filters != null && filters.isInitialized()) filters.cleanup();
        if (output != null) output.dispose();
        output = new FrameBuffer(size.width, size.height, 1);
        output.addColorTarget(newTarget(Image.Format.RGBA8));
        output.setDepthTarget(newTarget(Image.Format.Depth));
        view.setOutputFrameBuffer(output);
        var camera = view.getCamera();
        camera.resize(size.width, size.height, true);
        camera.setFrustumPerspective(size.angle, (float) size.width / size.height, 0.1f, 10000f);
        if (filters != null) {
            var context = (JmeOffscreenSurfaceContext) editor.getContext();
            context.setWidth(size.width);
            context.setHeight(size.height);
        }
        if (!transfer.isInitialized()) transfer.initialize(editor.getRenderManager(), view);
        applied = size;
    }

    // After the entire viewport has rendered, including the final post-processing pass.
    void present() {
        if (view.isEnabled() && output != null) {
            transfer.postFrame(output);
            usingPbo = transfer.isUsingPbo();
            var meter = metrics;
            if (meter != null) {
                meter.frame(System.nanoTime(), transfer.getReadbackCount(), applied.width, applied.height, usingPbo);
            }
        }
    }

    void close() {
        view.setEnabled(false);
        if (transfer.isInitialized()) transfer.cleanup();
        if (filters != null && filters.isInitialized()) filters.cleanup();
        view.setOutputFrameBuffer(null);
        if (output != null) output.dispose();
    }
}
