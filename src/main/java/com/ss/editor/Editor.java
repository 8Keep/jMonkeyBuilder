package com.ss.editor;

import com.jme3.app.SimpleApplication;
import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioRenderer;
import com.jme3.audio.Environment;
import com.jme3.bounding.BoundingSphere;
import com.jme3.environment.EnvironmentCamera;
import com.jme3.environment.LightProbeFactory;
import com.jme3.environment.generation.JobProgressAdapter;
import com.jme3.light.LightProbe;
import com.jme3.material.Material;
import com.jme3.material.TechniqueDef;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.FXAAFilter;
import com.jme3.post.filters.ToneMapFilter;
import com.jme3.renderer.Camera;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.ss.editor.config.Config;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.executor.impl.GLTaskExecutor;
import com.ss.editor.extension.loader.SceneLoader;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.WindowChangeFocusEvent;
import com.ss.rlib.logging.Logger;
import com.ss.rlib.logging.LoggerLevel;
import com.ss.rlib.logging.LoggerManager;
import com.ss.rlib.logging.impl.FolderFileListener;
import io.tlf.jme.jfx.injfx.ApplicationThreadExecutor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import javafx.application.Platform;
import tonegod.emitter.filter.TonegodTranslucentBucketFilter;
import static com.jme3.environment.LightProbeFactory.makeProbe;
import static com.ss.rlib.util.ObjectUtils.notNull;
import static com.ss.rlib.util.Utils.run;
import static java.nio.file.Files.createDirectories;

/**
 * The implementation of the {@link com.jme3.app.Application} of this Editor.
 *
 * @author JavaSaBr
 * @author pavl_g.
 */
public class Editor extends SimpleApplication {

    private final Node previewNode;
    private EditorViewport viewport;
    private EditorViewport preview;
    private ViewPort previewViewPort;
    private Camera previewCamera;
    private EnvironmentCamera environmentCamera;
    private EnvironmentCamera previewEnvironmentCamera;
    private LightProbe lightProbe;
    private LightProbe previewLightProbe;
    private FilterPostProcessor postProcessor;
    private FXAAFilter fxaaFilter;
    private ToneMapFilter toneMapFilter;
    private TonegodTranslucentBucketFilter translucentBucketFilter;
    private Material defaultMaterial;
    private static final Editor EDITOR = new Editor();

    private static final Logger LOGGER = LoggerManager.getLogger(Editor.class);

    /**
     * The empty job adapter for handling creating {@link LightProbe}.
     */
    private static final JobProgressAdapter<LightProbe> EMPTY_JOB_ADAPTER = new JobProgressAdapter<LightProbe>() {
        public void done(final LightProbe result) {
        }
    };

    private Editor() {
        this.previewNode = new Node("Preview Node");
    }

    /**
     * Gets instance.
     *
     * @return the instance
     */
    public static Editor getInstance() {
        return EDITOR;
    }

    /**
     * Prepare to start editor.
     *
     * @return the editor
     */
    public static Editor prepareToStart() {

        if (Config.DEV_DEBUG) {
            System.err.println("config is loaded.");
        }

        configureLogger();
        try {

            final EditorConfig config = EditorConfig.getInstance();
            final AppSettings settings = config.getSettings();

            EDITOR.setSettings(settings);
            EDITOR.setShowSettings(false);
            EDITOR.setPauseOnLostFocus(false);
            EDITOR.setDisplayStatView(false);
            EDITOR.setDisplayFps(false);

        } catch (final Exception e) {
            LOGGER.warning(e);
            throw new RuntimeException(e);
        }

        return EDITOR;
    }

    private static void configureLogger() {

        // disable the standard logger
        if (!Config.DEV_DEBUG) {
            java.util.logging.Logger.getLogger("").setLevel(Level.WARNING);
        }

        // configure our logger
        LoggerLevel.DEBUG.setEnabled(Config.DEV_DEBUG);
        LoggerLevel.INFO.setEnabled(true);
        LoggerLevel.ERROR.setEnabled(true);
        LoggerLevel.WARNING.setEnabled(true);

        final Path logFolder = Config.getFolderForLog();

        if (!Files.exists(logFolder)) {
            run(() -> createDirectories(logFolder));
        }

        LoggerManager.addListener(new FolderFileListener(logFolder));
    }

    @Override
    public void destroy() {
        try {
            if (viewport != null) viewport.close();
            if (preview != null) preview.close();
        } finally {
            super.destroy();
        }
    }

    void bind(EditorViewport viewport) {
        this.viewport = viewport;
    }

    /** Called on the jME thread when the asset chooser changes its selection. */
    public void setPreview(EditorViewport preview) {
        if (this.preview != null) this.preview.close();
        this.preview = preview;
    }

    @Override
    public void handleError(String message, Throwable error) {
        JFXApplication.getInstance().fail(message, error);
        stop(false);
    }

    @Override
    public void simpleInitApp() {

        renderManager.setPreferredLightMode(TechniqueDef.LightMode.SinglePass);
        renderManager.setSinglePassLightBatchSize(5);

        SceneLoader.install(this);

        final EditorConfig editorConfig = EditorConfig.getInstance();

        final AssetManager assetManager = getAssetManager();
        assetManager.registerLocator("", FolderAssetLocator.class);
        assetManager.addAssetEventListener(EditorConfig.getInstance());

        final AudioRenderer audioRenderer = getAudioRenderer();
        if (audioRenderer != null) audioRenderer.setEnvironment(new Environment(Environment.Garage));

        viewPort.setBackgroundColor(new ColorRGBA(50 / 255F, 50 / 255F, 50 / 255F, 1F));
        cam.setFrustumPerspective(55, (float) cam.getWidth() / cam.getHeight(), 1f, 10000);

        defaultMaterial = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");

        // create preview view port
        previewCamera = cam.clone();
        previewViewPort = renderManager.createPostView("Preview viewport", previewCamera);
        previewViewPort.setClearFlags(true, true, true);
        previewViewPort.attachScene(previewNode);
        previewViewPort.setEnabled(false);
        previewViewPort.setBackgroundColor(viewPort.getBackgroundColor());

        final Node guiNode = getGuiNode();
        guiNode.detachAllChildren();

        ExecutorManager.getInstance();

        flyCam.setDragToRotate(true);
        flyCam.setEnabled(false);

        postProcessor = new FilterPostProcessor(assetManager);

        fxaaFilter = new FXAAFilter();
        fxaaFilter.setEnabled(editorConfig.isFXAA());
        fxaaFilter.setSubPixelShift(1.0f / 4.0f);
        fxaaFilter.setVxOffset(0.0f);
        fxaaFilter.setSpanMax(8.0f);
        fxaaFilter.setReduceMul(1.0f / 8.0f);

        toneMapFilter = new ToneMapFilter();
        toneMapFilter.setEnabled(false);
        toneMapFilter.setWhitePoint(editorConfig.getToneMapFilterWhitePoint());
        toneMapFilter.setEnabled(editorConfig.isToneMapFilter());

        translucentBucketFilter = new TonegodTranslucentBucketFilter(true);
        translucentBucketFilter.setEnabled(false);

        postProcessor.addFilter(fxaaFilter);
        postProcessor.addFilter(toneMapFilter);
        postProcessor.addFilter(translucentBucketFilter);

        viewPort.setEnabled(false);
        viewPort.addProcessor(postProcessor);

        if (Config.ENABLE_PBR) {
            environmentCamera = new EnvironmentCamera(64, Vector3f.ZERO);
            previewEnvironmentCamera = new EnvironmentCamera(64, Vector3f.ZERO);
            stateManager.attach(environmentCamera);
            stateManager.attach(previewEnvironmentCamera);
        }

        Platform.runLater(JFXApplication.getInstance()::engineReady);
    }

    @Override
    public void loseFocus() {
        super.loseFocus();

        final WindowChangeFocusEvent event = new WindowChangeFocusEvent();
        event.setFocused(false);

        final FXEventManager eventManager = FXEventManager.getInstance();
        eventManager.notify(event);
    }

    @Override
    public void gainFocus() {
        super.gainFocus();

        final WindowChangeFocusEvent event = new WindowChangeFocusEvent();
        event.setFocused(true);

        final FXEventManager eventManager = FXEventManager.getInstance();
        eventManager.notify(event);
    }
    @Override
    public void simpleUpdate(final float tpf) {
        super.simpleUpdate(tpf);
        previewNode.updateLogicalState(tpf);
        previewNode.updateGeometricState();
    }

    @Override
    public void update() {
        ApplicationThreadExecutor.getInstance().execute();
        GLTaskExecutor.getInstance().dispatch();
        if (viewport != null) viewport.prepareFrame();
        if (preview != null) preview.prepareFrame();
        super.update();
        if (paused) return;
        if (viewport != null) viewport.present();
        if (preview != null) preview.present();
        if (listener != null) {
            listener.setLocation(cam.getLocation());
            listener.setRotation(cam.getRotation());
        }
    }

    /**
     * Gets post processor.
     *
     * @return the processor of post effects.
     */
    public FilterPostProcessor getPostProcessor() {
        return notNull(postProcessor);
    }

    /** Generate the first environment map when a viewport first needs lighting. */
    private static LightProbe refreshProbe(LightProbe probe, EnvironmentCamera camera, Node scene,
                                           JobProgressAdapter<LightProbe> progress) {
        if (camera == null) {
            progress.done(null);
            return null;
        }
        if (probe == null) {
            probe = makeProbe(camera, scene, progress);
            ((BoundingSphere) probe.getBounds()).setRadius(100);
            scene.addLight(probe);
        } else {
            LightProbeFactory.updateProbe(probe, camera, scene, progress);
        }
        return probe;
    }

    public void ensureSceneProbe() {
        if (lightProbe == null) updateProbe(EMPTY_JOB_ADAPTER);
    }

    public void updateProbe(JobProgressAdapter<LightProbe> progress) {
        lightProbe = refreshProbe(lightProbe, environmentCamera, rootNode, progress);
    }

    public void updatePreviewProbe(JobProgressAdapter<LightProbe> progress) {
        previewLightProbe = refreshProbe(previewLightProbe, previewEnvironmentCamera, previewNode, progress);
    }

    /**
     * Sets paused.
     *
     * @param paused true if this app is paused.
     */
    protected void setPaused(final boolean paused) {
        this.paused = paused;
    }

    /**
     * Gets preview view port.
     *
     * @return The preview view port.
     */
    public ViewPort getPreviewViewPort() {
        return previewViewPort;
    }

    /**
     * Gets preview camera.
     *
     * @return the camera for preview.
     */
    public Camera getPreviewCamera() {
        return previewCamera;
    }

    /**
     * Gets preview node.
     *
     * @return the node for preview.
     */
    public Node getPreviewNode() {
        return previewNode;
    }

    /**
     * Gets tone map filter.
     *
     * @return the filter of color correction.
     */
    public ToneMapFilter getToneMapFilter() {
        return toneMapFilter;
    }

    /**
     * Gets fxaa filter.
     *
     * @return The FXAA filter.
     */
    public FXAAFilter getFXAAFilter() {
        return fxaaFilter;
    }

    /**
     * Gets translucent bucket filter.
     *
     * @return the translucent bucket filter.
     */
    public TonegodTranslucentBucketFilter getTranslucentBucketFilter() {
        return translucentBucketFilter;
    }

    /**
     * Gets a default material.
     *
     * @return the default material.
     */
    public Material getDefaultMaterial() {
        return defaultMaterial;
    }
}
