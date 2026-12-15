package com.ss.editor.ui.component.editor;

import javafx.geometry.Point2D;
import javafx.scene.layout.StackPane;

/** The visible 3D canvas. jME and the FX image both use its local logical pixel coordinates. */
public final class ViewportPane extends StackPane {
    public Point2D toCameraPoint(double sceneX, double sceneY) {
        var local = sceneToLocal(sceneX, sceneY);
        return new Point2D(local.getX(), getHeight() - local.getY());
    }
}
