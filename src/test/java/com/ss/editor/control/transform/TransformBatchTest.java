package com.ss.editor.control.transform;

import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.ss.editor.util.LayerVisibility;
import java.util.List;
import org.junit.jupiter.api.Test;

import static com.ss.editor.control.transform.SceneEditorControl.TransformType.MOVE_TOOL;
import static com.ss.editor.control.transform.TransformBatch.Axis;
import static org.junit.jupiter.api.Assertions.*;

class TransformBatchTest {
    private static void near(Vector3f expected, Vector3f actual) {
        assertEquals(0, actual.distance(expected), .0001, () -> expected + " vs " + actual);
    }

    @Test void translatedOnceThroughRotatedNonuniformParentAndUndoIsExact() {
        var parent = new Node();
        parent.rotate(0, FastMath.HALF_PI, 0);
        parent.setLocalScale(2, 4, 3);
        var a = new Node();
        var b = new Node();
        parent.attachChild(a);
        a.attachChild(b);
        a.setLocalTranslation(2, 1, -3);
        var before = a.getLocalTransform().clone();
        var world = b.getWorldTranslation().clone();
        var batch = new TransformBatch(List.of(b, a, a));
        assertEquals(List.of(a), batch.targets());
        batch.translate(new Vector3f(2, 0, 0));
        batch.translate(new Vector3f(3, 0, 0));
        near(world.add(3, 0, 0), b.getWorldTranslation());
        batch.apply(false);
        assertEquals(before, a.getLocalTransform());
        batch.apply(true);
        near(world.add(3, 0, 0), b.getWorldTranslation());
        batch.translate(Vector3f.ZERO);
        assertFalse(batch.changed());
    }

    @Test void worldRotationAndUniformScaleUseTheCentroid() {
        var a = new Node();
        var b = new Node();
        var parent = new Node();
        parent.rotate(0, FastMath.HALF_PI, 0);
        parent.attachChild(b);
        b.setLocalTranslation(0, 0, 2);
        var batch = new TransformBatch(List.of(a, b));
        batch.rotate(Vector3f.UNIT_Z, 90);
        near(new Vector3f(1, -1, 0), a.getWorldTranslation());
        near(new Vector3f(1, 1, 0), b.getWorldTranslation());
        near(Vector3f.UNIT_Y, b.getWorldRotation().mult(Vector3f.UNIT_Z));
        batch.transform(Vector3f.ZERO, Axis.Z, 0, 2);
        near(new Vector3f(-1, 0, 0), a.getWorldTranslation());
        near(new Vector3f(3, 0, 0), b.getWorldTranslation());
        batch.scale(Axis.X, .5f);
        near(new Vector3f(.5f, 1, 1), a.getLocalScale());
        assertThrows(IllegalArgumentException.class, () -> batch.scale(Axis.X, 0));
    }

    @Test void dropFindsVisibleSupportBelowBoundsAndSkipsOtherTargets() {
        var root = new Node();
        var floor = new Geometry("Ground", new Box(10, .5f, 10));
        floor.move(0, -.5f, 0);
        root.attachChild(floor);
        var hidden = new Geometry("Hidden", new Box(10, .5f, 10));
        hidden.move(0, 1, 0);
        root.attachChild(hidden);
        LayerVisibility.setVisible(hidden, false);
        var parent = new Node();
        parent.setLocalScale(1, 2, 1);
        parent.rotate(0, .3f, 0);
        root.attachChild(parent);
        var top = new Geometry("Top", new Box(.5f, .5f, .5f));
        top.move(0, 5, 0);
        parent.attachChild(top);
        var lower = new Geometry("Lower", new Box(1, 1, 1));
        lower.move(0, 4, 0);
        root.attachChild(lower);
        var off = new Geometry("Unsupported", new Box(1, 1, 1));
        off.move(50, 8, 0);
        root.attachChild(off);
        root.updateGeometricState();
        var edit = new TransformBatch(List.of(top, lower, off));
        edit.dropToFloor(root, com.ss.editor.model.scene.ViewportVisibility.ALL);
        assertEquals(1, top.getWorldTranslation().y, .0001);
        assertEquals(1, lower.getWorldTranslation().y, .0001);
        assertEquals(8, off.getWorldTranslation().y);
        edit.apply(false);
        assertEquals(5, top.getLocalTranslation().y);
        assertEquals(4, lower.getLocalTranslation().y);
    }

    @Test void inspectorSetsOneMixedChannelAndPreservesAllOthers() {
        var a = new Node();
        var b = new Node();
        a.setLocalTranslation(1, 0, 3);
        b.setLocalTranslation(4, 0, 8);
        a.setLocalScale(2, 1, 1);
        b.rotate(.2f, .1f, .3f);
        var batch = new TransformBatch(List.of(a, b));
        var fields = TransformField.POSITION.common(batch.targets());
        assertTrue(Float.isNaN(fields.x()));
        assertEquals(0, fields.y());
        assertTrue(Float.isNaN(fields.z()));
        batch.setLocal(TransformField.POSITION, Axis.X, 3);
        near(new Vector3f(3, 0, 3), a.getLocalTranslation());
        near(new Vector3f(3, 0, 8), b.getLocalTranslation());
        assertEquals(2, a.getLocalScale().x);
        assertThrows(IllegalArgumentException.class,
                () -> batch.setLocal(TransformField.SCALE, Axis.Y, Float.POSITIVE_INFINITY));
        batch.setLocal(TransformField.ROTATION, Axis.Y, 45);
        assertEquals(FastMath.QUARTER_PI, b.getLocalRotation().toAngles(null)[1], .0001);
        assertEquals(.2f, b.getLocalRotation().toAngles(null)[0], .0001);
        batch.apply(false);
        assertEquals(.1f, b.getLocalRotation().toAngles(null)[1], .0001);
    }

    @Test void invalidInputsCannotPartiallyChangeTheGroup() {
        var a = new Node();
        var b = new Node();
        var singular = new Node();
        singular.attachChild(b);
        singular.setLocalScale(1, 0, 1);
        var batch = new TransformBatch(List.of(a, b));
        assertThrows(IllegalArgumentException.class, () -> batch.translate(Vector3f.UNIT_X));
        near(Vector3f.ZERO, a.getLocalTranslation());
        assertFalse(batch.changed());
        assertThrows(IllegalArgumentException.class, () -> new SnapSettings(true, Float.NaN, 1, 1));
    }

    @Test void dragUsesViewportPixelsAndTogglingSnapDoesNotAccumulateError() {
        var cam = new Camera(800, 600);
        cam.setFrustumPerspective(60, 4f / 3, .1f, 100);
        cam.setLocation(new Vector3f(0, 0, 10));
        cam.lookAt(Vector3f.ZERO, Vector3f.UNIT_Y);
        cam.update();
        var item = new Node();
        var batch = new TransformBatch(List.of(item));
        var drag = new GizmoDrag(batch, MOVE_TOOL, Axis.X, Quaternion.IDENTITY, cam, new Vector2f(400, 300));
        var snapped = SnapSettings.DEFAULT.toggle();
        var cursor = new Vector2f(435, 300);
        drag.update(cursor, snapped);
        near(Vector3f.UNIT_X, item.getLocalTranslation());
        drag.update(cursor, snapped.toggle());
        assertEquals(.6736, item.getLocalTranslation().x, .001);
        cursor.set(365, 300);
        drag.update(cursor, snapped);
        near(Vector3f.UNIT_X.negate(), item.getLocalTranslation());
        assertEquals(-15, snapped.angle(-7.5f));
        assertEquals(1.1, snapped.factor(1.12f), .0001);
    }
}
