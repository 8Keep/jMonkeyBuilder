package com.ss.editor.state.editor.impl.scene;

import com.jme3.material.Material;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SelectionOverlayTest {
    @Test void aGroupUsesItsRotatedWorldBoundsAndTracksChildMotion() {
        var tools = new Node();
        var overlay = new SelectionOverlay(tools, new Material());
        var group = new Node();
        var child = new Geometry("Offset", new Box(1, 2, 3));
        group.attachChild(child);
        group.scale(2);
        group.rotate(0, FastMath.HALF_PI, 0);
        child.setLocalTranslation(4, 0, 0);
        group.updateGeometricState();
        overlay.select(List.of(group));
        Spatial box = ((Node) tools.getChild(0)).getChild(0);
        assertEquals(0, box.getLocalTranslation().distance(new Vector3f(0, 0, -8)), .0001f);
        assertEquals(0, box.getLocalScale().distance(new Vector3f(6, 4, 2)), .0001f);
        child.move(1, 0, 0);
        group.updateGeometricState();
        overlay.update();
        assertEquals(0, box.getLocalTranslation().z + 10, .0001f);
    }

    @Test void largeSelectionUsesOneTightBoxEvenWhenOriginsAreOutsideTheMeshes() {
        var tools = new Node();
        var overlay = new SelectionOverlay(tools, new Material());
        var shapes = (Node) tools.getChild(0);
        List<Spatial> targets = new ArrayList<>();
        int limit = SelectionOverlay.INDIVIDUAL_LIMIT;
        for (int i = 0; i <= limit; i++) {
            var group = new Node();
            var child = new Geometry("Mesh", new Box(1, 1, 1));
            group.attachChild(child);
            child.setLocalTranslation(10 + i, 0, 0);
            group.updateGeometricState();
            targets.add(group);
        }
        overlay.select(targets.subList(0, limit));
        assertEquals(limit, shapes.getQuantity());
        overlay.select(targets);
        assertEquals(1, shapes.getQuantity());
        assertEquals(10 + limit / 2f, shapes.getChild(0).getLocalTranslation().x);
        assertEquals(1 + limit / 2f, shapes.getChild(0).getLocalScale().x);
        overlay.select(List.of());
        assertEquals(0, shapes.getQuantity());
    }
}
