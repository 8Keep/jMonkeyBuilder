package com.ss.editor;

import com.jme3.bounding.BoundingBox;
import com.jme3.bounding.BoundingSphere;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.ss.editor.model.CameraFraming;
import com.ss.editor.model.CameraPose;
import com.ss.editor.model.ViewportMetrics;
import com.ss.editor.ui.component.editor.state.impl.SceneFileEditorState;
import java.io.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ViewportToolsTest {
    @Test
    void frameRespectsTheNarrowerDimensionAndFitsBoxCorners() {
        var camera = new Camera(800, 600);
        camera.setFrustumPerspective(60, 2, .1f, 1000);
        var bounds = new BoundingSphere(1, Vector3f.ZERO);
        assertEquals(2.2, CameraFraming.distance(camera, bounds), .001);
        assertEquals(2.2 * Math.sqrt(3), CameraFraming.distance(camera, new BoundingBox(Vector3f.ZERO, 1, 1, 1)), .001);
        camera.setFrustumPerspective(60, .5f, .1f, 1000);
        assertTrue(CameraFraming.distance(camera, bounds) > 3.9f);
    }

    @Test
    void bookmarksSurviveSessionRestoreAndCannotBeMutatedByTheLiveCamera() throws Exception {
        var state = new SceneFileEditorState();
        var pose = new CameraPose(1, 2, 3, .6f, .4f, 12);
        state.bookmark(1, pose);
        pose.center().zero();
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(state);
        }
        try (var input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            var loaded = (SceneFileEditorState) input.readObject();
            assertEquals(pose, loaded.bookmark(1));
            assertEquals(new Vector3f(1, 2, 3), loaded.bookmark(1).center());
            assertNull(loaded.bookmark(2));
        }
    }

    @Test
    void separateRenderAndDeliveryRatesAndAccumulateBytesAcrossResize() {
        var metrics = new ViewportMetrics();
        for (int i = 0; i <= 100; i++) {
            metrics.frame(1 + i * 10_000_000L, 400 + i / 2, i <= 50 ? 512 : 1024, 512, true);
        }
        var sample = metrics.latest();
        assertEquals(100, sample.framesPerSecond());
        assertEquals(10, sample.p95Millis());
        assertEquals(50, sample.readbacksPerSecond());
        assertEquals(75, sample.mebibytesPerSecond());
        metrics.reset();
        assertNull(metrics.latest());
    }
}
