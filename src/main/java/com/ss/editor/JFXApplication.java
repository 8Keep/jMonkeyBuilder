package com.ss.editor;

import com.ss.editor.config.Config;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.executor.impl.GLTaskExecutor;
import com.ss.editor.manager.*;
import com.ss.editor.ui.builder.EditorFXSceneBuilder;
import com.ss.editor.ui.component.editor.area.EditorAreaComponent;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import com.ss.editor.ui.scene.EditorFXScene;
import io.tlf.jme.jfx.injfx.JmeOffscreenSurfaceContext;
import io.tlf.jme.jfx.injfx.input.JfxMouseInput;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.WindowEvent;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Owns the JavaFX stage and coordinates the offscreen renderer.
 *
 * @author JavaSaBr
 * @author pavl_g
 */
public class JFXApplication extends Application {

    private final GLTaskExecutor executor = GLTaskExecutor.getInstance();
    private final Editor editor = Editor.getInstance();
    private final EditorConfig editorConfig = EditorConfig.getInstance();

    private static final AtomicReference<JFXApplication> INSTANCE = new AtomicReference<>();
    private volatile EditorFXScene scene;
    private volatile EditorViewport sceneProcessor;
    private Stage stage;

    private volatile boolean closing;
    private volatile Throwable failure;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        if (!INSTANCE.compareAndSet(null, this)) {
            throw new IllegalStateException("The editor has already started");
        }
        observeWindowChanges(setupDefaultStageConfig(stage));
        Editor.prepareToStart().start(false);
    }

    /** Called on the FX thread only after jME has finished constructing its scene. */
    void engineReady() {
        if (closing) return;
        try {
            scene = EditorFXSceneBuilder.build(stage);
            var image = scene.getViewportImage();
            var context = (JmeOffscreenSurfaceContext) editor.getContext();
            image.getProperties().put(JfxMouseInput.PROP_INVERSE_Y_COORD, true);
            image.getProperties().put(JfxMouseInput.PROP_USE_LOCAL_COORDS, true);
            context.getMouseInput().bind(image);
            context.getKeyInput().bind(image);
            sceneProcessor = new EditorViewport(image, editor, editor.getViewPort(), true);
            executor.addToExecute(() -> editor.bind(sceneProcessor));
            stage.focusedProperty().addListener((observable, oldValue, focused) ->
                    executor.addToExecute(() -> editor.setPaused(editorConfig.isStopRenderOnLostFocus() && !focused)));

            ResourceManager.getInstance();
            JavaFXImageManager.getInstance();
            FileIconManager.getInstance();
            WorkspaceManager.getInstance();
            ClasspathManager.getInstance();
            scene.notifyFinishBuild();
            EditorAreaComponent area = scene.findComponent(EditorAreaComponent.ID);
            Runnable cancelGesture = () -> {
                if (area.getCurrentEditor() instanceof AbstractSceneFileEditor<?, ?, ?, ?> active) {
                    active.cancelTransform();
                }
            };
            stage.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ESCAPE) cancelGesture.run();
            });
            stage.focusedProperty().addListener((observable, before, focused) -> {
                if (!focused) cancelGesture.run();
            });
            stage.setOnCloseRequest(event -> {
                if (!area.confirmClose()) event.consume();
            });
        } catch (Throwable error) {
            fail("Unable to initialize the editor", error);
        }
    }

    public void requestExit() {
        stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
    }

    void fail(String message, Throwable error) {
        failure = error == null ? new IllegalStateException(message) : error;
        System.err.println(message);
        failure.printStackTrace();
        Platform.exit();
    }

    Throwable getFailure() {
        return failure;
    }

    @Override
    public void stop() {
        closing = true;
        try {
            if (sceneProcessor != null) {
                EditorAreaComponent area = scene.findComponent(EditorAreaComponent.ID);
                area.getTabs().forEach(tab -> {
                    if (tab.getUserData() instanceof SceneFileEditor level) {
                        level.playSession().close();
                    }
                });
                var context = (JmeOffscreenSurfaceContext) editor.getContext();
                context.getKeyInput().unbind();
                context.getMouseInput().unbind();
            }
            if (editor.getContext() != null) editor.stop(true);
            if (sceneProcessor != null && failure == null) {
                editorConfig.save();
                WorkspaceManager.getInstance().save();
            }
        } finally {
            ResourceManager.shutdown();
            if (sceneProcessor != null) ClasspathManager.getInstance().close();
            ExecutorManager.getInstance().shutdown();
        }
    }

    private void observeWindowChanges(final EditorConfig setupConfig) {
        if (!stage.isMaximized()) {
            stage.centerOnScreen();
        }

        stage.widthProperty().addListener((observable, oldValue, newValue) -> {
            if (stage.isMaximized()) {
                return;
            }
            setupConfig.setScreenWidth(newValue.intValue());
        });

        stage.heightProperty().addListener((observable, oldValue, newValue) -> {
            if (stage.isMaximized()) {
                return;
            }
            setupConfig.setScreenHeight(newValue.intValue());
        });

        stage.maximizedProperty().addListener((observable, oldValue, newValue) ->
                setupConfig.setMaximized(newValue));
    }

    private EditorConfig setupDefaultStageConfig(final Stage stage) {
        stage.initStyle(StageStyle.DECORATED);
        stage.setMinHeight(600);
        stage.setMinWidth(800);
        stage.setWidth(editorConfig.getScreenWidth());
        stage.setHeight(editorConfig.getScreenHeight());
        stage.setMaximized(editorConfig.isMaximized());
        stage.setTitle(Config.TITLE);
        stage.show();
        return editorConfig;
    }

    /**
     * Get the current JavaFX scene.
     *
     * @return the JavaFX scene.
     */
    public EditorFXScene getScene() {
        return scene;
    }

    /**
     * Get the current scene processor of this application.
     *
     * @return the scene processor.
     */
    public EditorViewport getSceneProcessor() {
        return sceneProcessor;
    }

    /**
     * Gets instance.
     *
     * @return the instance
     */
    public static JFXApplication getInstance() {
        return INSTANCE.get();
    }
}
