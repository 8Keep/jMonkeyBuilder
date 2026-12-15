package com.ss.editor.ui.component.editor;

import com.ss.editor.model.scene.SceneSelection;
import javafx.geometry.Point2D;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

/** The visible 3D canvas. jME and the FX image both use its local logical pixel coordinates. */
public final class ViewportPane extends StackPane {
    private final Rectangle marquee = new Rectangle();

    public ViewportPane() {
        marquee.setId("selection-marquee");
        marquee.setManaged(false);
        marquee.setMouseTransparent(true);
        marquee.setVisible(false);
        getChildren().add(marquee);
    }

    public void showMarquee(SceneSelection.Rectangle box) {
        marquee.setVisible(box != null);
        if (box == null) return;
        double left = Math.clamp(box.left(), 0, getWidth());
        double top = Math.clamp(getHeight() - box.top(), 0, getHeight());
        marquee.setX(left);
        marquee.setY(top);
        marquee.setWidth(Math.max(0, Math.min(getWidth(), box.right()) - left));
        marquee.setHeight(Math.max(0, Math.min(getHeight(), getHeight() - box.bottom()) - top));
    }

    public Point2D toCameraPoint(double sceneX, double sceneY) {
        var local = sceneToLocal(sceneX, sceneY);
        return new Point2D(local.getX(), getHeight() - local.getY());
    }
}
