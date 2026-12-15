package com.ss.editor.model.scene;

import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.ss.editor.util.LayerVisibility;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SceneSelectionTest {
    private static Camera camera() {
        var camera = new Camera(800, 600);
        camera.setFrustumPerspective(60, 4f / 3, .1f, 100);
        camera.setLocation(new Vector3f(0, 0, 10));
        camera.lookAt(Vector3f.ZERO, Vector3f.UNIT_Y);
        camera.update();
        return camera;
    }

    @Test void isolateKeepsSelectedSubtreesAcrossParentsAndPreservesCullHints() {
        var root = new Node();
        var group = new Node();
        var kept = new Node();
        var inside = new Node();
        var outside = new Node();
        var other = new Node();
        root.attachChild(group);
        root.attachChild(other);
        group.attachChild(kept);
        group.attachChild(outside);
        kept.attachChild(inside);
        var mask = ViewportVisibility.isolate(root, List.of(kept, other));
        assertTrue(mask.test(inside));
        assertTrue(mask.test(other));
        assertFalse(mask.test(outside));
        assertEquals(Spatial.CullHint.Inherit, outside.getLocalCullHint());
        assertFalse(mask.hide(List.of(group)).test(inside));
        assertTrue(mask.test(inside));
        assertTrue(ViewportVisibility.ALL.test(outside));
    }

    @Test void hiddenFrontObjectDoesNotBlockPickingAndMarqueeKeepsLinksAtomic() {
        var root = new Node();
        var prefab = new AssetLinkNode();
        var cube = new Geometry("Cube", new Box(1, 1, 1));
        prefab.attachChild(cube);
        root.attachChild(prefab);
        var front = new Node();
        var obstacle = new Geometry("Hidden", new Box(1, 1, 1));
        front.attachChild(obstacle);
        front.setLocalTranslation(0, 0, 4);
        root.attachChild(front);
        var back = new Geometry("Behind camera", new Box(1, 1, 1));
        back.setLocalTranslation(0, 0, 20);
        root.attachChild(back);
        root.updateGeometricState();
        var center = new Vector2f(400, 300);
        var rectangle = SceneSelection.Rectangle.between(new Vector2f(420, 310), new Vector2f(380, 290));
        var camera = camera();
        assertSame(obstacle, SceneSelection.pick(root, camera, center, ViewportVisibility.ALL));
        LayerVisibility.setVisible(front, false);
        assertSame(cube, SceneSelection.pick(root, camera, center, ViewportVisibility.ALL));
        assertEquals(List.of(prefab), SceneSelection.inside(root, camera, rectangle));
        LayerVisibility.setVisible(front, true);
        assertEquals(List.of(prefab, obstacle), SceneSelection.inside(root, camera, rectangle));
        prefab.setCullHint(Spatial.CullHint.Always);
        assertEquals(List.of(obstacle), SceneSelection.inside(root, camera, rectangle));
    }
}
