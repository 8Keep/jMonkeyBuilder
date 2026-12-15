package com.ss.editor;

import com.jme3.math.Vector3f;
import com.ss.editor.control.transform.SnapSettings;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import java.io.IOException;
import javafx.event.EventType;
import javafx.geometry.Point2D;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/** Exercise the actual mesh, projection, input bridge, picking and release path together. */
final class GizmoSmoke {
    private int phase;
    private long waitUntil;
    private Point2D handle;
    private Point2D destination;

    boolean advance(SceneFileEditor editor, EditorViewport viewport, ImageView view) throws IOException {
        if (viewport.getReadbackCount() < waitUntil) return false;
        var cube = editor.getCurrentModel().getChild("Cube");
        var position = ExecutorManager.getInstance().onRenderThread(() -> cube.getLocalTranslation().clone());
        switch (phase) {
            case 0 -> {
                editor.setSnapping(new SnapSettings(true, .25f, 15, .1f));
                editor.frame(true);
            }
            case 1, 5 -> {
                handle = greenHandle(view);
                var center = new Point2D(view.getFitWidth() / 2, view.getFitHeight() / 2);
                destination = handle.add(handle.subtract(center).normalize().multiply(46));
                mouse(view, MouseEvent.MOUSE_MOVED, handle);
                mouse(view, MouseEvent.MOUSE_PRESSED, handle);
            }
            case 2, 6 -> mouse(view, MouseEvent.MOUSE_DRAGGED, destination);
            case 3, 7 -> {
                if (position.x != 0 || position.y != 0 || position.z <= 0 || position.z % .25f != 0 || editor.isDirty()) {
                    throw new AssertionError("Expected snapped +Z preview, got " + position + " from " + handle);
                }
                if (phase == 3) {
                    view.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE,
                            false, false, false, false));
                }
                mouse(view, MouseEvent.MOUSE_RELEASED, destination);
            }
            case 4, 9 -> {
                if (editor.isDirty() || !position.equals(Vector3f.ZERO)) {
                    throw new AssertionError("Cancel or undo did not restore the starting pose");
                }
                if (phase == 9) {
                    editor.setSnapping(SnapSettings.DEFAULT);
                    System.out.println("Verified visible gizmo drag, snapping, Escape, release and undo");
                    return true;
                }
            }
            case 8 -> {
                if (!editor.isDirty() || position.z <= 0) throw new AssertionError("Drag did not commit");
                editor.undo();
            }
            default -> throw new AssertionError(phase);
        }
        waitUntil = viewport.getReadbackCount() + 4;
        phase++;
        return false;
    }

    private static Point2D greenHandle(ImageView view) {
        // The solid green Z arrow is brighter than the grid. Its centroid lies inside the pick mesh.
        var image = view.getImage();
        var pixels = image.getPixelReader();
        int count = 0, sumX = 0, sumY = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = pixels.getArgb(x, y);
                if ((rgb & 0x00ff00) < 0x00f000 || (rgb & 0xff00ff) != 0) continue;
                count++;
                sumX += x;
                sumY += y;
            }
        }
        if (count < 10) throw new AssertionError("No visible Z handle");
        return new Point2D((double) sumX / count, (double) sumY / count);
    }

    private static void mouse(ImageView view, EventType<MouseEvent> type, Point2D local) {
        var point = view.localToScene(local);
        boolean move = type == MouseEvent.MOUSE_MOVED;
        view.fireEvent(new MouseEvent(type, point.getX(), point.getY(), 0, 0,
                move ? MouseButton.NONE : MouseButton.PRIMARY, 0, false, false, false, false,
                !move && type != MouseEvent.MOUSE_RELEASED, false, false, false, false, false, null));
    }
}
