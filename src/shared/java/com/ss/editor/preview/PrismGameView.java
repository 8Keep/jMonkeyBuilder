package com.ss.editor.preview;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.plugins.FileLocator;
import com.jme3.export.binary.BinaryImporter;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.ss.editor.extension.loader.SceneLoader;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.play.SceneSnapshot;
import com.sun.prism.es2.SharedTextureView;
import io.tlf.jme.jfx.interop.SharedJmeRenderer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Optional ES2 view. The producer never borrows live jME resources from the authoring renderer. */
public final class PrismGameView implements GameView {
    @Override
    public CompletableFuture<Void> show(Window owner, SceneSnapshot snapshot) {
        return ExecutorManager.getInstance().supplyAsync(() -> load(snapshot))
                .thenComposeAsync(model -> new Surface(snapshot, model).open(owner), Platform::runLater);
    }

    private static Spatial load(SceneSnapshot snapshot) {
        try (snapshot) {
            var assets = new DesktopAssetManager(true);
            SceneLoader.register(assets);
            assets.registerLocator(snapshot.project().toString(), FileLocator.class);
            var loader = new BinaryImporter();
            loader.setAssetManager(assets);
            var scene = (Spatial) loader.load(snapshot.file().toFile());
            // This is a geometry preview. User code and physics belong in the Play process.
            scene.depthFirstTraversal(item -> {
                for (int i = item.getNumControls() - 1; i >= 0; i--) item.removeControl(item.getControl(i));
            });
            scene.updateGeometricState();
            return scene;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private record Orbit(float yaw, float pitch, float zoom) {
        static final Orbit HOME = new Orbit(0, 0, 1);
    }

    private static final class Surface extends AnimationTimer {
        private final AtomicLong draws = new AtomicLong();
        private final SharedTextureView texture;
        private final Label stats = new Label("Measuring…");
        private final ToggleButton turntable = new ToggleButton("Orbit");
        private final Pane pane = new Pane();
        private final Stage stage = new Stage();
        private final CompletableFuture<Void> closed = new CompletableFuture<>();
        private volatile Orbit orbit = Orbit.HOME;
        private boolean disposing;
        private double startX;
        private double startY;
        private long previous;
        private long sample;
        private long lastDraws;

        Surface(SceneSnapshot snapshot, Spatial model) {
            var eye = snapshot.eye();
            float radius = model.getWorldBound() == null ? 10 :
                    Math.max(.1f, eye.distance(model.getWorldBound().getCenter()));
            var center = eye.add(snapshot.orientation().mult(Vector3f.UNIT_Z).multLocal(radius));
            var renderer = new SharedJmeRenderer((view, seconds) -> {
                if (view.getScenes().isEmpty()) {
                    view.setBackgroundColor(new ColorRGBA(.08f, .09f, .12f, 1));
                    view.attachScene(model);
                }
                var camera = view.getCamera();
                snapshot.configure(camera);
                Orbit pose = orbit;
                if (!pose.equals(Orbit.HOME)) {
                    var orientation = new Quaternion().fromAngleAxis(pose.yaw, Vector3f.UNIT_Y)
                            .mult(snapshot.orientation()).multLocal(new Quaternion().fromAngleAxis(pose.pitch, Vector3f.UNIT_X));
                    camera.setRotation(orientation);
                    camera.setLocation(center.subtract(orientation.mult(Vector3f.UNIT_Z).multLocal(radius * pose.zoom)));
                }
                draws.incrementAndGet();
            });
            texture = new SharedTextureView(800, 480, renderer);
            texture.setId("shared-surface");
            texture.setManaged(false);
            pane.getChildren().add(texture);
            pane.setPrefSize(800, 480);
            pane.widthProperty().addListener(o -> texture.setWidth(Math.max(1, Math.floor(pane.getWidth()))));
            pane.heightProperty().addListener(o -> texture.setHeight(Math.max(1, Math.floor(pane.getHeight()))));
            pane.setOnMousePressed(event -> {
                startX = event.getSceneX();
                startY = event.getSceneY();
                turntable.setSelected(false);
            });
            pane.setOnMouseDragged(event -> {
                var pose = orbit;
                orbit = new Orbit(pose.yaw + (float) (startX - event.getSceneX()) * .008f,
                        Math.clamp(pose.pitch + (float) (startY - event.getSceneY()) * .008f, -1.5f, 1.5f), pose.zoom);
                startX = event.getSceneX();
                startY = event.getSceneY();
            });
            pane.setOnScroll(event -> {
                var pose = orbit;
                orbit = new Orbit(pose.yaw, pose.pitch,
                        Math.clamp(pose.zoom * (float) Math.exp(-event.getDeltaY() * .003), .01f, 100));
            });
        }

        CompletableFuture<Void> open(Window owner) {
            var reset = new Button("Reset camera");
            reset.setOnAction(event -> {
                turntable.setSelected(false);
                orbit = Orbit.HOME;
            });
            var close = new Button("Close");
            close.setOnAction(event -> dispose());
            turntable.setId("shared-orbit");
            var toolbar = new HBox(12, turntable, reset, new Label("Drag to orbit    Scroll to zoom"), stats, close);
            toolbar.setStyle("-fx-alignment: center-left; -fx-padding: 8 14; -fx-base: #353b46; -fx-background-color: #282e38;");
            var scene = new Scene(new BorderPane(pane, null, null, toolbar, null));
            scene.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ESCAPE) dispose();
            });
            stage.setTitle("Game view  •  Shared GPU texture");
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setMinWidth(670);
            stage.setMinHeight(300);
            stage.setScene(scene);
            stage.setOnCloseRequest(event -> {
                event.consume();
                dispose();
            });
            stage.setOnHidden(event -> dispose());
            stage.show();
            start();
            return closed;
        }

        @Override public void handle(long now) {
            if (sample == 0) sample = now;
            if (previous != 0 && turntable.isSelected()) {
                var pose = orbit;
                orbit = new Orbit(pose.yaw + (now - previous) * 4e-10f, pose.pitch, pose.zoom);
            }
            previous = now;
            if (now - sample >= 1_000_000_000L) {
                long count = draws.get();
                double rate = (count - lastDraws) * 1e9 / (now - sample);
                stats.setText(Math.round(rate) + " draws/s   •   Shared GL");
                if (Boolean.getBoolean("editor.benchmark")) {
                    System.out.printf("Shared preview %.0fx%.0f, %.2f draws/s%n", pane.getWidth(), pane.getHeight(), rate);
                }
                lastDraws = count;
                sample = now;
            }
            texture.requestFrame();
        }

        private void dispose() {
            if (disposing) return;
            disposing = true;
            stop();
            pane.getChildren().clear();
            texture.disposeAsync().whenCompleteAsync((unused, error) -> {
                stage.hide();
                if (error == null) closed.complete(null);
                else closed.completeExceptionally(error);
            }, Platform::runLater);
        }
    }
}
