package com.ss.editor;

import com.jme3.export.binary.BinaryExporter;
import com.jme3.export.binary.BinaryImporter;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.extension.scene.SceneNode;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.manager.JavaFXImageManager;
import com.ss.editor.ui.component.editor.area.EditorAreaComponent;
import com.ss.editor.ui.component.editor.impl.GLSLFileEditor;
import com.ss.editor.ui.component.editor.impl.TextFileEditor;
import com.ss.editor.ui.component.editor.impl.material.MaterialFileEditor;
import com.ss.editor.ui.component.editor.impl.model.ModelFileEditor;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.ChangedCurrentAssetFolderEvent;
import com.ss.editor.ui.event.impl.FileChangedEvent;
import com.ss.editor.ui.event.impl.RequestedOpenFileEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.stage.Window;
import org.fxmisc.richtext.CodeArea;

/** Standalone JVM. Use the same editor events as the folder chooser and asset browser. */
public final class EditorSmoke {
    private static volatile Throwable failure;
    private static volatile boolean complete;

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            failure = error;
            error.printStackTrace();
            Platform.exit();
        });
        Application.launch(SmokeApplication.class, args);
        if (JFXApplication.getInstance().getFailure() != null) failure = JFXApplication.getInstance().getFailure();
        if (failure != null || !complete) {
            throw new AssertionError("Editor smoke failed", failure);
        }
    }

    public static final class SmokeApplication extends JFXApplication {
        private Path material;
        private Path model;
        private Path scene;
        private Path text;
        private Path shader;
        private CompletableFuture<Void> previews;
        private int phase;
        private NavigationSmoke navigation;
        private long nextSample;
        private long idleStart;
        private boolean dialogChecksPassed;
        private EditorAreaComponent area;
        private long beforeResize;
        private double initialWidth;

        @Override
        void engineReady() {
            super.engineReady();
            if (getFailure() != null) return;
            try {
                area = getScene().findComponent(EditorAreaComponent.ID);
                Path root = Files.createTempDirectory(Path.of(System.getProperty("user.home")), "assets-");
                material = root.resolve("Smoke.j3m");
                Files.writeString(material, """
                        Material Smoke : Common/MatDefs/Misc/Unshaded.j3md {
                            MaterialParameters {
                                Color : 1.0 0.0 0.0 1.0
                            }
                        }
                        """);
                model = root.resolve("Cube.j3o");
                scene = root.resolve("Level.j3s");
                text = Files.writeString(root.resolve("Notes.txt"), "\uFEFFbefore\r\n");
                shader = Files.writeString(root.resolve("Smoke.frag"), "void main() {}\n");
                var cube = new Geometry("Cube", new Box(1, 1, 1));
                var unshaded = new Material(Editor.getInstance().getAssetManager(), "Common/MatDefs/Misc/Unshaded.j3md");
                unshaded.setColor("Color", ColorRGBA.Blue);
                cube.setMaterial(unshaded);
                var node = new Node("Model");
                node.attachChild(cube);
                BinaryExporter.getInstance().save(node, model.toFile());
                var level = new SceneNode();
                level.setName("Level");
                level.attachChild(cube.clone());
                if (Boolean.getBoolean("editor.benchmark")) {
                    level.attachChild(new BenchScene(Editor.getInstance().getAssetManager()).district());
                }
                BinaryExporter.getInstance().save(level, scene.toFile());
                EditorConfig.getInstance().setCurrentAsset(root);
                var change = new ChangedCurrentAssetFolderEvent();
                change.setNewAssetFolder(root);
                FXEventManager.getInstance().notify(change);
                open(material);
                new AnimationTimer() {
                    final long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();

                    @Override
                    public void handle(long now) {
                        try {
                            if (System.nanoTime() > deadline) throw new AssertionError("Timed out waiting for an editor frame in phase " + phase);
                            if (!checkFrame()) return;
                            stop();
                            complete = true;
                            Platform.exit();
                        } catch (Throwable error) {
                            stop();
                            fail("Smoke check failed", error);
                        }
                    }
                }.start();
            } catch (Throwable error) {
                fail("Could not open smoke project", error);
            }
        }

        private void open(Path file) {
            System.out.println("Opening " + file.getFileName());
            var request = new RequestedOpenFileEvent();
            request.setFile(file);
            request.setNeedShow(true);
            FXEventManager.getInstance().notify(request);
        }

        private void verifyScene(Path path) throws IOException {
            var loader = new BinaryImporter();
            loader.setAssetManager(Editor.getInstance().getAssetManager());
            var loaded = (Node) loader.load(path.toFile());
            if (!Boolean.TRUE.equals(loaded.getUserData("pendingEdit"))) {
                throw new AssertionError("Save overtook a queued render-thread edit");
            }
            if (loaded.getChild("Cube") == null) throw new AssertionError("Saved scene lost its geometry");
        }

        // Dialog.showAndWait needs an event callback outside an animation pulse.
        private void checkConflicts(TextFileEditor editor, TextArea field) {
            try {
                field.setText("local edits");
                Files.writeString(text, "changed outside the editor");
                var changed = new FileChangedEvent();
                changed.setFile(text);
                FXEventManager.getInstance().notify(changed);
                if (!field.getText().equals("local edits")) throw new AssertionError("External edit lost local changes");
                Platform.runLater(this::cancelDialog);
                if (area.saveAll() || !editor.isDirty() || !Files.readString(text).equals("changed outside the editor")) {
                    throw new AssertionError("Conflict cancellation failed");
                }
                Platform.runLater(this::cancelDialog);
                area.closeCurrent();
                if (area.getCurrentEditor() != editor || !editor.isDirty()) throw new AssertionError("Lost dirty tab");
                System.out.println("Verified save all, CRLF, external edits and cancelled close");
                dialogChecksPassed = true;
            } catch (Throwable error) {
                fail("Document safety failed", error);
            }
        }

        private void cancelDialog() {
            for (var window : Window.getWindows()) {
                if (window.getScene().getRoot() instanceof DialogPane dialog) {
                    ((Button) dialog.lookupButton(ButtonType.CANCEL)).fire();
                    return;
                }
            }
            fail("Missing confirmation dialog", null);
        }

        private static CompletableFuture<Void> verifyPreview(Path screenshot) {
            var images = JavaFXImageManager.getInstance();
            return images.preview(screenshot, 120, 120).thenCompose(first ->
                    images.preview(screenshot, 120, 120).thenAccept(second -> {
                        if (first == null || first != second || first.getWidth() != 120 || first.getHeight() >= 120) {
                            throw new AssertionError("Expected a cached landscape thumbnail");
                        }
                    }));
        }

        private boolean checkFrame() throws Exception {
            var viewport = getSceneProcessor();
            Image image = getScene().getViewportImage().getImage();
            if (phase == 2 && navigation != null) {
                if (navigation.advance((SceneFileEditor) area.getCurrentEditor())) phase++;
                return false;
            }
            if (phase == 1 || phase == 2) {
                if (phase == 1 && !(area.getCurrentEditor() instanceof ModelFileEditor)) return false;
                if (phase == 2 && !(area.getCurrentEditor() instanceof SceneFileEditor)) return false;
                if (image == null || viewport.getReadbackCount() < beforeResize + 6) return false;
                var active = (AbstractSceneFileEditor<?, ?, ?, ?>) area.getCurrentEditor();
                var root = active.getCurrentModel();
                ExecutorManager.getInstance().addEditorThreadTask(() -> root.setUserData("pendingEdit", true));
                if (!active.save()) throw new AssertionError("File save failed");
                verifyScene(active.getEditFile());
                if (Boolean.getBoolean("editor.requirePbo") && !viewport.isUsingPbo()) {
                    throw new AssertionError("PBO transfer unavailable in " + active.getFileName());
                }
                if (Boolean.getBoolean("editor.syncReadback") && viewport.isUsingPbo()) {
                    throw new AssertionError("Synchronous readback was requested but PBOs are active");
                }
                beforeResize = viewport.getReadbackCount();
                if (phase == 1) {
                    phase++;
                    open(scene);
                } else {
                    navigation = new NavigationSmoke(getScene(), viewport);
                }
                return false;
            }
            if (phase == 3) {
                if (!(area.getCurrentEditor() instanceof TextFileEditor editor) || viewport.isEnabled()) return false;
                var field = (TextArea) editor.getPage().lookup(".text-area");
                if (!"before\n".equals(field.getText()) || editor.isDirty()) throw new AssertionError("Text load");
                field.setText("after\n");
                if (!editor.isDirty()) throw new AssertionError("Missed text edit");
                if (!area.saveAll()) throw new AssertionError("Save all failed");
                if (editor.isDirty() || !"\uFEFFafter\r\n".equals(Files.readString(text))) {
                    throw new AssertionError("Save lost the BOM or CRLF");
                }
                Platform.runLater(() -> checkConflicts(editor, field));
                beforeResize = viewport.getReadbackCount();
                idleStart = System.nanoTime();
                phase++;
                return false;
            }
            if (phase == 4) {
                if (!dialogChecksPassed || System.nanoTime() - idleStart < 500_000_000) return false;
                if (viewport.getReadbackCount() != beforeResize) throw new AssertionError("Idle viewport copied a frame");
                if (!previews.isDone()) return false;
                previews.join();
                open(shader);
                phase++;
                return false;
            }
            if (phase == 5 || phase == 6) {
                if (!(area.getCurrentEditor() instanceof GLSLFileEditor editor)) return false;
                var code = (CodeArea) editor.getPage().lookup(".code-area");
                if (phase == 5) {
                    if (editor.isDirty() || !"void main() {}\n".equals(code.getText())) throw new AssertionError("GLSL load");
                    code.replaceText("// draft");
                    code.replaceText("uniform float time;\nvoid main() {}\n");
                    if (!editor.isDirty()) throw new AssertionError("Missed GLSL edit");
                    phase++;
                    return false;
                }
                if (!code.getStyleOfChar(8).contains("value-type")) return false;
                if (!editor.save() || editor.isDirty() || !code.getText().equals(Files.readString(shader))) {
                    throw new AssertionError("Shader save failed");
                }
                System.out.println("Verified model, scene, text, idle viewport, thumbnail cache and shader highlighting");
                return true;
            }
            if (image == null || !(area.getCurrentEditor() instanceof MaterialFileEditor editor)) return false;
            var pane = editor.viewport();
            if (image.getWidth() != Math.round(pane.getWidth()) || image.getHeight() != Math.round(pane.getHeight())) return false;
            if (image.getWidth() >= getScene().getWidth() || image.getHeight() >= getScene().getHeight()) {
                throw new AssertionError("Framebuffer includes editor chrome");
            }
            var color = image.getPixelReader().getColor((int) image.getWidth() / 2, (int) image.getHeight() / 2);
            if (System.nanoTime() > nextSample) {
                nextSample = System.nanoTime() + Duration.ofSeconds(2).toNanos();
                System.out.println("Material center " + color + ", readbacks " + viewport.getReadbackCount());
            }
            if (color.getRed() < .7 || color.getBlue() > .2 || color.getGreen() > .2) return false;
            if (beforeResize == 0) {
                beforeResize = viewport.getReadbackCount();
                initialWidth = image.getWidth();
                var snapshot = getScene().snapshot(null);
                var screenshot = Path.of(System.getProperty("editor.screenshot"));
                Files.createDirectories(screenshot.getParent());
                javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(snapshot, null), "png", screenshot.toFile());
                previews = verifyPreview(screenshot);
                var mid = pane.localToScene(pane.getWidth() / 2, pane.getHeight() / 2);
                var center = snapshot.getPixelReader().getColor((int) mid.getX(), (int) mid.getY());
                if (center.getRed() < .7 || center.getBlue() > .2) throw new AssertionError("Viewport obscured " + center);
                if (com.ss.editor.ui.Icons.SAVE_16.getPixelReader().getArgb(2, 2) >>> 24 == 0) {
                    throw new AssertionError("Save icon missing");
                }
                System.out.println("Verified material at " + image.getWidth() + "x" + image.getHeight());
                getScene().getWindow().setWidth(980);
                return false;
            }
            if (image.getWidth() >= initialWidth || getScene().getWidth() > 1000 || viewport.getReadbackCount() <= beforeResize + 2) return false;
            if (!editor.save()) throw new AssertionError("Save failed");
            if (!Files.readString(material).contains("Color")) throw new AssertionError("Missing saved color");
            System.out.printf("Verified resized viewport %.0fx%.0f in %.0fx%.0f, %.1f%% fewer pixels%n",
                    image.getWidth(), image.getHeight(), getScene().getWidth(), getScene().getHeight(),
                    100 * (1 - image.getWidth() * image.getHeight() / getScene().getWidth() / getScene().getHeight()));
            beforeResize = viewport.getReadbackCount();
            phase++;
            open(model);
            return false;
        }
    }
}
