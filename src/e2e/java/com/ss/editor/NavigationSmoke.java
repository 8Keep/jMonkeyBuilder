package com.ss.editor;

import com.jme3.scene.Spatial;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.model.scene.SceneSelection;
import com.ss.editor.model.ViewportMetrics;
import com.ss.editor.state.editor.impl.scene.AbstractSceneEditorAppState;
import com.ss.editor.ui.component.bar.EditorMenuBarComponent;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import com.ss.editor.ui.navigation.SearchPalette;
import com.ss.editor.ui.scene.EditorFXScene;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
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
    private enum Phase { PICK, GIZMO, PLAY, COMMANDS, MONITOR, BOOKMARK, DISTRICT, BULK_SELECT, SELECT, FRAME, CAPTURE, SHARED, OPEN }

    private final boolean district = Boolean.getBoolean("editor.benchmark");
    private Phase phase = Phase.PICK;
    private long startReadbacks;
    private CompletableFuture<Void> pick;
    private int measured;
    private List<Spatial> districtObjects;
    private int selections;
    private long nextReadback;
    private final GizmoSmoke gizmo = new GizmoSmoke();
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

    // Measure the synchronous FX work separately from scene traversal and eventual presentation.
    // Give JavaFX and jME a chance to process each selection before repeating it on the expanded tree.
    private boolean measureSelection(SceneFileEditor editor) {
        if (viewport.getReadbackCount() < nextReadback) return false;
        if (selections > 0) {
            var selected = editor.selectedObjects();
            if (selected.size() != districtObjects.size()
                    || !new HashSet<>(selected).containsAll(districtObjects)) {
                throw new AssertionError("District selection lost or substituted objects");
            }
            editor.selectObjects(List.of());
            if (selections == 6) return true;
        }
        long start = System.nanoTime();
        editor.selectObjects(districtObjects);
        long elapsed = System.nanoTime() - start;
        System.out.printf(java.util.Locale.ROOT, "District selection %d (%d objects) FX call %.2f ms%n",
                ++selections, districtObjects.size(), elapsed / 1e6);
        nextReadback = viewport.getReadbackCount() + 3;
        return false;
    }

    boolean advance(SceneFileEditor editor) throws IOException {
        switch (phase) {
            case PICK -> {
                if (district) {
                    commands();
                    return false;
                }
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
                phase = Phase.GIZMO;
            }
            case GIZMO -> {
                if (!gizmo.advance(editor, viewport, scene.getViewportImage())) return false;
                if (Boolean.getBoolean("editor.playSmoke")) phase = Phase.PLAY;
                else commands();
            }
            case PLAY -> {
                if (play.advance(editor, this::fire)) commands();
            }
            case COMMANDS -> {
                if (choose("perf mon", "Performance monitor")) phase = Phase.MONITOR;
            }
            case MONITOR -> {
                if (viewport.sample() == null) return false;
                fire("Save camera 1");
                phase = Phase.BOOKMARK;
            }
            case BOOKMARK -> {
                if (!editor.hasBookmark(1)) return false;
                fire("Frame entire scene");
                if (district) phase = Phase.DISTRICT;
                else findCube();
            }
            case DISTRICT -> {
                if (!benchmark()) return false;
                var root = editor.getCurrentModel();
                districtObjects = ExecutorManager.getInstance().onRenderThread(() ->
                        SceneSelection.matching(root, item -> true));
                if (districtObjects.size() != 1026) throw new AssertionError("Incomplete district fixture");
                phase = Phase.BULK_SELECT;
            }
            case BULK_SELECT -> {
                if (!measureSelection(editor)) return false;
                if (Boolean.getBoolean("editor.sharedTexture")) preview();
                else findCube();
            }
            case SELECT -> {
                if (choose("Cube", "Cube")) phase = Phase.FRAME;
            }
            case FRAME -> {
                fire("Frame selection");
                fire("30 fps");
                phase = Phase.CAPTURE;
            }
            case CAPTURE -> {
                var monitor = (Label) scene.lookup("#performance-monitor");
                if (!monitor.getText().contains("MiB/s")) return false;
                var screenshot = Path.of(System.getProperty("editor.screenshot")).resolveSibling("scene.png");
                javax.imageio.ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(scene.snapshot(null), null),
                        "png", screenshot.toFile());
                System.out.println("Viewport sample " + monitor.getText());
                fire("Unrestricted");
                fire("Performance monitor");
                if (!district && Boolean.getBoolean("editor.sharedTexture")) preview();
                else quickOpen();
            }
            case SHARED -> {
                if (!shared.advance(viewport, district)) return false;
                if (district) findCube();
                else quickOpen();
            }
            case OPEN -> {
                if (!choose("notes txt", "Notes.txt")) return false;
                System.out.println("Verified command palette, camera tools, scene search, monitor and quick open");
                return true;
            }
        }
        return false;
    }

    String step() { return phase.name(); }

    private void commands() {
        fire("Command palette");
        phase = Phase.COMMANDS;
    }

    private void findCube() {
        fire("Find scene object");
        phase = Phase.SELECT;
    }

    private void preview() {
        fire("Shared GPU preview");
        phase = Phase.SHARED;
    }

    private void quickOpen() {
        fire("Recall camera 1");
        fire("Quick open asset");
        phase = Phase.OPEN;
    }
}
