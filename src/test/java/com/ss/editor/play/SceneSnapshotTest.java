package com.ss.editor.play;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.export.binary.BinaryImporter;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.extension.scene.SceneNode;
import com.ss.editor.extension.scene.filter.EditableSceneFilter;
import com.ss.editor.extension.scene.filter.impl.*;
import com.ss.editor.util.LayerVisibility;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.*;

class SceneSnapshotTest {
    @TempDir Path root;

    @Test void playArgumentsKeepTheCameraAndProjectIndependentOfLaterEdits() throws Exception {
        var folder = Files.createDirectory(root.resolve("Scene α β"));
        var camera = new Camera(800, 600);
        camera.setLocation(new Vector3f(4, 2, 10));
        var rotation = new Quaternion().fromAngles(.4f, -.7f, .1f);
        camera.setRotation(rotation);
        camera.setFrustumPerspective(47, 4f / 3, .01f, 500);
        var capture = SceneSnapshot.export(folder, new Node("Scene"), camera);
        try (capture) {
            camera.setLocation(Vector3f.ZERO);
            camera.setRotation(Quaternion.IDENTITY);
            var child = SceneSnapshot.parse(capture.arguments().toArray(String[]::new));
            assertEquals(capture, child);
            assertTrue(Files.isRegularFile(child.file()));
            var target = new Camera(1920, 1080);
            child.configure(target);
            assertEquals(new Vector3f(4, 2, 10), target.getLocation());
            assertEquals(rotation, target.getRotation());
            assertEquals(47f, target.getFov(), .001f);
            assertEquals(16f / 9, target.getFrustumRight() / target.getFrustumTop(), .0001f);
        }
        assertFalse(Files.exists(capture.file()));
        capture.close();
        assertTrue(Files.isDirectory(folder));
    }

    private SceneNode reload(SceneNode scene) throws IOException {
        try (var snapshot = SceneSnapshot.export(root, scene, new Camera(800, 600))) {
            var loader = new BinaryImporter();
            loader.setAssetManager(new DesktopAssetManager(true));
            return (SceneNode) loader.load(snapshot.file().toFile());
        }
    }

    @Test void layerIdentityAndAuthoredCullHintsSurviveCloneAndExport() throws IOException {
        var scene = new SceneNode();
        var layer = new SceneLayer("Sky", true);
        layer.show();
        scene.addLayer(layer);
        var item = new Node("Skybox");
        item.setCullHint(Spatial.CullHint.Never);
        SceneLayer.setLayer(layer, item);
        scene.attachChild(item);
        var clone = (SceneNode) scene.clone(true);
        assertNotSame(layer, clone.getLayers().get(0));
        assertSame(clone.getLayers().get(0), SceneLayer.getLayer(clone.getChild(0)));
        LayerVisibility.setVisible(item, false);
        var loaded = reload(scene);
        var copy = loaded.getLayers().get(0);
        assertTrue(copy.isBuiltIn() && copy.isShowed());
        assertSame(copy, SceneLayer.getLayer(loaded.getChild(0)));
        assertEquals(Spatial.CullHint.Never, loaded.getChild(0).getLocalCullHint());
        assertEquals(Spatial.CullHint.Always, item.getLocalCullHint());
        LayerVisibility.setVisible(item, true);
    }

    static Stream<EditableSceneFilter<?>> filters() {
        return Stream.of(new EditableSceneBloomFilter(), new EditableObjectsBloomFilter(),
                new EditableSceneAndObjectsBloomFilter(), new EditableCartoonEdgeFilter(),
                new EditableColorOverlayFilter(), new EditableDepthOfFieldFilter(),
                new EditableFXAAFilter(), new EditableFogFilter(), new EditablePosterizationFilter(),
                new EditableRadialBlurFilter(), new EditableToneMapFilter());
    }

    @ParameterizedTest @MethodSource("filters")
    void filterSettingsAreEditableAfterCloningAndLoading(EditableSceneFilter<?> filter) throws IOException {
        var scene = new SceneNode();
        scene.addFilter(filter);
        filter.setEnabled(false);
        var clone = (SceneNode) scene.clone(true);
        var loaded = reload(scene);
        for (var other : new SceneNode[]{clone, loaded}) {
            var copy = (EditableSceneFilter<?>) other.getFilters().get(0);
            assertEquals(filter.getClass(), copy.getClass());
            assertFalse(copy.isEnabled());
            copy.setEnabled(true);
            assertFalse(filter.isEnabled());
            var properties = copy.getEditableProperties();
            assertFalse(properties.isEmpty());
            for (var property : properties) {
                assertSame(copy, property.getObject());
                assertNotNull(property.getValue());
            }
            other.removeFilter(copy);
            assertTrue(other.getFilters().isEmpty());
            assertEquals(1, scene.getFilters().size());
        }
    }
}
