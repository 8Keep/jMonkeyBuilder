package com.ss.editor;

import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.model.ViewportMetrics;
import com.ss.editor.state.editor.impl.scene.AbstractSceneEditorAppState;
import com.ss.editor.ui.component.bar.EditorMenuBarComponent;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import com.ss.editor.ui.navigation.SearchPalette;
import com.ss.editor.ui.scene.EditorFXScene;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Window;

/** Drive the real menu and keyboard picker. Each step waits for the preceding FX or render update. */
final class NavigationSmoke {
    private final EditorMenuBarComponent bar;
    private final EditorFXScene scene;
    private final EditorViewport viewport;
    private int step;
    private long startReadbacks;
    private CompletableFuture<Void> pick;
    private int measured;
    private final PlaySmoke play = new PlaySmoke();
    private final SharedViewSmoke shared = new SharedViewSmoke();
    private ViewportMetrics.Sample previous;

    NavigationSmoke(EditorFXScene scene, EditorViewport viewport) {
        this.bar = scene.findComponent("EditorMenuBarComponent");
        this.scene = scene;
        this.viewport = viewport;
    }

    private void fire(String label) {
        for (var menu : bar.getMenus()) {
            if (fire(menu, label)) return;
        }
        throw new AssertionError("Missing command " + label);
    }

    private boolean fire(Menu menu, String label) {
        for (var item : menu.getItems()) {
            if (item instanceof Menu sub && fire(sub, label)) return true;
            if (!label.equals(item.getText())) continue;
            if (item.isDisable()) throw new AssertionError("Disabled command " + label);
            item.fire();
            return true;
        }
        return false;
    }

    private boolean choose(String query, String expected) {
        for (var window : Window.getWindows()) {
            var root = window.getScene().getRoot();
            if (!(root.lookup("#palette-query") instanceof TextField field)) continue;
            if (!query.equals(field.getText())) {
                field.setText(query);
                return false;
            }
            var list = (ListView<?>) root.lookup("#palette-results");
            var selected = (SearchPalette.Result) list.getSelectionModel().getSelectedItem();
            if (selected == null) return false;
            if (!selected.name().equals(expected)) throw new AssertionError(selected);
            field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
            return true;
        }
        return false;
    }

    private void moveMouse(double x, double y) {
        var view = scene.getViewportImage();
        var coordinates = view.localToScene(x, y);
        view.fireEvent(new MouseEvent(MouseEvent.MOUSE_MOVED, coordinates.getX(), coordinates.getY(), 0, 0,
                MouseButton.NONE, 0, false, false, false, false, false, false, false, false, false, false, null));
    }

    private void verifyPick(SceneFileEditor editor) {
        var pane = editor.viewport();
        var location = pane.localToScene(pane.getWidth() / 2, pane.getHeight() / 2);
        var point = pane.toCameraPoint(location.getX(), location.getY());
        var state = (AbstractSceneEditorAppState<?, ?>) editor.getStates().first();
        pick = CompletableFuture.runAsync(() -> {
            var cursor = Editor.getInstance().getInputManager().getCursorPosition();
            if (Math.abs(cursor.x - point.getX()) > 1 || Math.abs(cursor.y - point.getY()) > 1) {
                throw new AssertionError("Cursor " + cursor + " does not match drop point " + point);
            }
            var geometry = state.getGeometryByScreenPos(cursor.x, cursor.y);
            if (geometry == null || !"Cube".equals(geometry.getName())) throw new AssertionError("Missed cube");
            System.out.println("Verified local mouse, drop coordinates and jME ray pick");
        }, ExecutorManager.getInstance()::addEditorThreadTask);
    }

    private boolean benchmark() throws IOException {
        var sample = viewport.sample();
        if (sample == null || previous == sample) return false;
        previous = sample;
        if (++measured <= 2) return false;
        System.out.println("District steady interval " + sample);
        if (measured < 6) return false;
        var file = Path.of(System.getProperty("editor.screenshot")).resolveSibling("district.png");
        javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(scene.snapshot(null), null),
                "png", file.toFile());
        return true;
    }

    boolean advance(SceneFileEditor editor) throws IOException {
        switch (step) {
            case 0 -> {
                if (!Boolean.getBoolean("editor.benchmark")) {
                    var pane = editor.viewport();
                    if (startReadbacks == 0) {
                        startReadbacks = viewport.getReadbackCount();
                        moveMouse(10, 10);
                        moveMouse(pane.getWidth() / 2, pane.getHeight() / 2);
                        return false;
                    }
                    if (viewport.getReadbackCount() < startReadbacks + 3) return false;
                    if (pick == null) verifyPick(editor);
                    if (!pick.isDone()) return false;
                    pick.join();
                    SceneWorkflowSmoke.run(editor, this::fire);
                    if (Boolean.getBoolean("editor.playSmoke")) {
                        step = 9;
                        return false;
                    }
                }
                fire("Command palette");
            }
            case 1 -> { if (!choose("perf mon", "Performance monitor")) return false; }
            case 2 -> {
                if (viewport.sample() == null) return false;
                fire("Save camera 1");
            }
            case 3 -> {
                if (!editor.hasBookmark(1)) return false;
                fire("Frame entire scene");
                if (Boolean.getBoolean("editor.benchmark")) {
                    step = 8;
                    return false;
                }
                fire("Find scene object");
            }
            case 4 -> { if (!choose("Cube", "Cube")) return false; }
            case 5 -> {
                fire("Frame selection");
                fire("30 fps");
            }
            case 6 -> {
                var monitor = (Label) scene.lookup("#performance-monitor");
                if (!monitor.getText().contains("MiB/s")) return false;
                var screenshot = Path.of(System.getProperty("editor.screenshot")).resolveSibling("scene.png");
                javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(scene.snapshot(null), null),
                        "png", screenshot.toFile());
                System.out.println("Viewport sample " + monitor.getText());
                fire("Unrestricted");
                fire("Performance monitor");
                if (Boolean.getBoolean("editor.sharedTexture")) {
                    fire("Shared GPU preview");
                    step = 10;
                    return false;
                }
                fire("Recall camera 1");
                fire("Quick open asset");
            }
            case 7 -> {
                if (!choose("notes txt", "Notes.txt")) return false;
                System.out.println("Verified command palette, camera tools, scene search, monitor and quick open");
                return true;
            }
            case 8 -> {
                if (!benchmark()) return false;
                step = 4;
                fire("Find scene object");
                return false;
            }
            case 9 -> {
                if (!play.advance(editor, this::fire)) return false;
                fire("Command palette");
                step = 1;
                return false;
            }
            case 10 -> {
                if (!shared.advance(viewport)) return false;
                fire("Recall camera 1");
                fire("Quick open asset");
                step = 7;
                return false;
            }
            default -> throw new AssertionError(step);
        }
        step++;
        return false;
    }
}
