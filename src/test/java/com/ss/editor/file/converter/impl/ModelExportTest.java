package com.ss.editor.file.converter.impl;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.plugins.FileLocator;
import com.jme3.export.JmeExporter;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.ss.editor.file.AtomicFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ModelExportTest {
    @TempDir Path temp;
    private Path root, materials, target;
    private DesktopAssetManager assets;

    @BeforeEach void setup() throws IOException {
        root = Files.createDirectory(temp.resolve("project"));
        materials = Files.createDirectory(root.resolve("Materials"));
        target = root.resolve("box.j3o");
        assets = manager();
    }

    private DesktopAssetManager manager() {
        var manager = new DesktopAssetManager(true);
        manager.registerLocator(root.toString(), FileLocator.class);
        return manager;
    }

    private Geometry box(String name, ColorRGBA color) {
        var geometry = new Geometry("Cube", new Box(1, 1, 1));
        var mat = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setName(name);
        mat.setColor("Color", color.clone());
        geometry.setMaterial(mat);
        return geometry;
    }

    private ModelExport export(boolean overwrite) {
        return new ModelExport(root, root, "box.j3o", materials, overwrite);
    }

    @Test void failingBinaryExporterPreservesThePreviousModel() throws IOException {
        Files.writeString(target, "previous");
        var broken = new Node() {
            @Override public void write(JmeExporter exporter) throws IOException {
                super.write(exporter);
                throw new IOException("component export failed");
            }
        };
        assertThrows(IOException.class, () -> export(false).write(assets, () -> broken));
        assertEquals("previous", Files.readString(target));
        try (var files = Files.list(root)) {
            assertFalse(files.anyMatch(AtomicFiles::isStagingFile));
        }
    }

    @Test void changeDuringImportIsNotOverwritten() throws IOException {
        var geometry = box("Paint", ColorRGBA.Red);
        var plain = new ModelExport(root, root, "box.j3o", null, false);
        assertThrows(IOException.class, () -> plain.write(assets, () -> {
            try {
                Files.writeString(target, "created by another editor");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return geometry;
        }));
        assertEquals("created by another editor", Files.readString(target));
        assertNull(geometry.getMaterial().getKey());
    }

    @Test void extractedMaterialsHaveDistinctProjectRelativeKeysAndReloadFromDisk() throws IOException {
        var node = new Node();
        node.attachChild(box("Metal", ColorRGBA.Red));
        node.attachChild(box("metal", ColorRGBA.Blue));
        node.attachChild(box(null, ColorRGBA.Green));
        export(false).write(assets, () -> node);
        var loaded = (Node) manager().loadModel("box.j3o");
        var keys = new java.util.HashSet<String>();
        int index = 0;
        for (var expected : new ColorRGBA[]{ColorRGBA.Red, ColorRGBA.Blue, ColorRGBA.Green}) {
            var material = ((Geometry) loaded.getChild(index++)).getMaterial();
            assertEquals(expected, material.getParamValue("Color"));
            String key = material.getKey().getName();
            assertTrue(key.startsWith("Materials/"));
            assertTrue(Files.exists(root.resolve(key)));
            assertTrue(keys.add(key.toLowerCase(java.util.Locale.ROOT)));
        }
    }

    @Test void reusesOrReplacesMaterialsAccordingToTheSettingEvenWithAWarmCache() throws IOException {
        export(true).write(assets, () -> box("Shell", ColorRGBA.Red));
        export(false).write(assets, () -> box("Shell", ColorRGBA.Blue));
        assertEquals(ColorRGBA.Red, assets.loadMaterial("Materials/Shell.j3m").getParamValue("Color"));
        var updated = box("Shell", ColorRGBA.Blue);
        export(true).write(assets, () -> updated);
        assertEquals(ColorRGBA.Blue, updated.getMaterial().getParamValue("Color"));
        var reopened = (Geometry) manager().loadModel("box.j3o");
        assertEquals(ColorRGBA.Blue, reopened.getMaterial().getParamValue("Color"));
    }

    @ParameterizedTest @ValueSource(strings = {"../other.j3o", "other\\box.j3o", "source.obj", ""})
    void rejectsInvalidOutputNamesBeforeLoading(String name) {
        var invalid = new ModelExport(root, root, name, null, false);
        assertThrows(IOException.class, () -> invalid.write(assets, () -> fail("must reject output first")));
    }

    @Test void generatedNamesCannotWriteOutsideTheSelectedFolder() throws IOException {
        var geometry = box("../Paint", ColorRGBA.Red);
        var existing = Files.writeString(root.resolve("Paint.j3m"), "original");
        export(true).write(assets, () -> geometry);
        assertEquals("original", Files.readString(existing));
        String key = geometry.getMaterial().getKey().getName();
        // Windows can give JUnit an 8.3 temp path that expands when the model is loaded.
        assertEquals(materials.toRealPath(), root.resolve(key).toRealPath().getParent());
    }

    @Test void refusesExternalOutputDirectories() {
        var other = new ModelExport(root, temp, "box.j3o", null, false);
        assertThrows(IOException.class, () -> other.write(assets, Node::new));
        var outside = new ModelExport(root, root, "box.j3o", temp, true);
        assertThrows(IOException.class, () -> outside.write(assets, () -> box("Shell", ColorRGBA.Red)));
        assertFalse(Files.exists(temp.resolve("Shell.j3m")));
        assertFalse(Files.exists(target));
    }
}
