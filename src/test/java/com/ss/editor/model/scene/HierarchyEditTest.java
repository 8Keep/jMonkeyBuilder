package com.ss.editor.model.scene;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.ModelKey;
import com.jme3.asset.plugins.FileLocator;
import com.jme3.export.binary.BinaryExporter;
import com.jme3.export.binary.BinaryImporter;
import com.jme3.math.Vector3f;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class HierarchyEditTest {
    @TempDir Path root;

    @Test void discontiguousSiblingsAndMultipleParentsKeepTheirOrder() {
        var group = new Node();
        var a = new Node("a");
        var b = new Node("b");
        var c = new Node("c");
        var d = new Node("d");
        group.attachChild(a);
        group.attachChild(b);
        group.attachChild(c);
        b.attachChild(d);
        List<Spatial> selection = List.of(c, d, a);
        var copy = HierarchyEdit.duplicate(selection);
        copy.apply(true);
        assertEquals(List.of("a", "a copy", "b", "c", "c copy"), group.getChildren().stream().map(Spatial::getName).toList());
        assertEquals(2, b.getQuantity());
        copy.apply(false);
        assertEquals(List.of(a, b, c), group.getChildren());
        var delete = HierarchyEdit.remove(selection);
        delete.apply(true);
        assertEquals(List.of(b), group.getChildren());
        assertEquals(0, b.getQuantity());
        delete.apply(false);
        assertEquals(List.of(a, b, c), group.getChildren());
        assertSame(d, b.getChild(0));
    }

    @Test void linkedSubtreeRoundTripsInAnUnmodifiedJmeLoader() throws IOException {
        var assets = new DesktopAssetManager();
        assets.registerLocator(root.toString(), FileLocator.class);
        assets.registerLoader(BinaryImporter.class, "j3o");
        var level = new Node("Level");
        var a = new Node("A");
        var b = new Node("B");
        a.setLocalTranslation(2, 0, 0);
        b.setLocalTranslation(6, 0, 0);
        level.attachChild(a);
        level.attachChild(b);
        var link = Prefabs.create(assets, root, "Tower", List.of(a, b));
        assertEquals(new Vector3f(4, 0, 0), link.getLocalTranslation());
        var edit = HierarchyEdit.replace(List.of(a, b), link);
        edit.apply(true);
        assertEquals(2, level.getChild("A").getWorldTranslation().x);
        assertEquals(6, level.getChild("B").getWorldTranslation().x);
        var path = root.resolve("level.j3o");
        BinaryExporter.getInstance().save(level, path.toFile());
        var reloaded = (Node) assets.loadModel("level.j3o");
        var instance = (AssetLinkNode) reloaded.getChild(0);
        assertEquals(new ModelKey("Prefabs/Tower.j3o"), Prefabs.source(instance));
        assertEquals(1, instance.getQuantity());
        var changed = new Node("Revision");
        BinaryExporter.getInstance().save(changed, root.resolve("Prefabs/Tower.j3o").toFile());
        Prefabs.refresh(assets, reloaded);
        assertEquals(1, instance.getQuantity());
        assertEquals("Revision", instance.getChild(0).getName());
        var unpacked = Prefabs.unpack(instance);
        assertNotSame(unpacked.getChild(0), instance.getChild(0));
        assertEquals(link.getLocalTranslation(), unpacked.getLocalTranslation());
        edit.apply(false);
        assertEquals(List.of(a, b), level.getChildren());
        assertThrows(FileAlreadyExistsException.class, () -> Prefabs.create(assets, root, "Tower", List.of(a, b)));
        assertThrows(IllegalArgumentException.class, () -> Prefabs.create(assets, root, "../escape", List.of(a)));
    }
}
