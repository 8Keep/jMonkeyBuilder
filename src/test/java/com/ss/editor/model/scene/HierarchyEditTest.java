package com.ss.editor.model.scene;

import com.jme3.asset.AssetNotFoundException;
import com.jme3.asset.DesktopAssetManager;
import com.ss.editor.util.LayerVisibility;
import com.ss.editor.extension.loader.SceneLoader;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.extension.scene.SceneNode;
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

    @Test void groupAndReparentPreserveWorldPoseAndExactHistory() {
        var root = new Node();
        var a = new Node();
        var gap = new Node();
        var b = new Node();
        root.attachChild(a);
        root.attachChild(gap);
        root.attachChild(b);
        root.rotate(.45f, .2f, 1);
        root.setLocalScale(1, 2, 3);
        a.setLocalTranslation(3, 4, 1);
        b.setLocalTranslation(-1, 2, 3);
        b.rotate(.1f, .4f, .5f);
        var initial = b.getLocalTransform().clone();
        var group = HierarchyEdit.group(List.of(b, a));
        var world = b.getWorldTransform().clone();
        var pivot = (Node) group.apply(true).selection().getFirst();
        assertEquals(new Vector3f(1, 3, 2), pivot.getLocalTranslation());
        assertEquals(List.of(a, b), pivot.getChildren());
        samePose(world, b);
        group.apply(false);
        assertEquals(List.of(a, gap, b), root.getChildren());
        assertEquals(initial, b.getLocalTransform());
        group.apply(true);
        pivot.rotate(.6f, 0, 0);
        pivot.setLocalScale(2, 1, .5f);
        var moved = b.getWorldTransform().clone();
        var ungroup = HierarchyEdit.ungroup(pivot);
        ungroup.apply(true);
        samePose(moved, b);
        assertEquals(List.of(a, b, gap), root.getChildren());
        ungroup.apply(false);
        assertEquals(List.of(a, b), pivot.getChildren());
        gap.setLocalScale(-1, 2, 3);
        gap.rotate(.1f, .8f, 0);
        gap.move(10, 20, 30);
        var reparent = HierarchyEdit.reparent(List.of(b), gap);
        reparent.apply(true);
        samePose(moved, b);
        reparent.apply(false);
        assertSame(pivot, b.getParent());
        samePose(moved, b);
        assertThrows(IllegalArgumentException.class, () -> HierarchyEdit.reparent(List.of(pivot), b));
        pivot.setUserData("metadata", true);
        assertFalse(HierarchyEdit.canUngroup(pivot));
        gap.setLocalScale(0);
        assertThrows(IllegalArgumentException.class, () -> HierarchyEdit.reparent(List.of(b), gap));
        assertSame(pivot, b.getParent());
    }

    private static void samePose(com.jme3.math.Transform pose, Spatial item) {
        assertEquals(0, item.getWorldTranslation().distance(pose.getTranslation()), .0001);
        assertEquals(0, item.getWorldScale().distance(pose.getScale()), .0001);
        assertEquals(1, Math.abs(item.getWorldRotation().dot(pose.getRotation())), .0001);
    }

    @Test void duplicatesKeepLayerVisibilityAndPrefabsCannotFlattenHiddenObjects() {
        var level = new Node();
        var group = new Node("Group");
        var child = new Node("Hidden");
        level.attachChild(group);
        group.attachChild(child);
        child.setCullHint(Spatial.CullHint.Never);
        var layer = new SceneLayer();
        SceneLayer.setLayer(layer, child);
        LayerVisibility.setVisible(child, false);
        HierarchyEdit.duplicate(List.of(group)).apply(true);
        var copied = ((Node) level.getChild(1)).getChild(0);
        assertSame(layer, SceneLayer.getLayer(copied));
        assertFalse(LayerVisibility.isVisible(copied));
        LayerVisibility.setVisible(copied, true);
        assertEquals(Spatial.CullHint.Never, copied.getLocalCullHint());
        assertEquals(Spatial.CullHint.Always, child.getLocalCullHint());
        var assets = new DesktopAssetManager();
        assertThrows(IllegalArgumentException.class, () -> Prefabs.create(assets, root, "Hidden", List.of(group)));
        LayerVisibility.setVisible(child, true);
        assertThrows(IllegalArgumentException.class, () -> Prefabs.create(assets, root, "Mixed", List.of(group)));
    }

    @Test void missingSourceLeavesEveryLiveInstanceIntact() throws IOException {
        var assets = new DesktopAssetManager();
        assets.registerLocator(root.toString(), FileLocator.class);
        assets.registerLoader(BinaryImporter.class, "j3o");
        var level = new Node();
        var original = new Node("Original");
        level.attachChild(original);
        var first = Prefabs.create(assets, root, "First", List.of(original));
        var second = Prefabs.create(assets, root, "Second", List.of(original));
        level.attachChild(first);
        level.attachChild(second);
        var a = first.getChild(0);
        var b = second.getChild(0);
        BinaryExporter.getInstance().save(new Node("New"), root.resolve("Prefabs/First.j3o").toFile());
        java.nio.file.Files.delete(root.resolve("Prefabs/Second.j3o"));
        assertThrows(AssetNotFoundException.class, () -> Prefabs.refresh(assets, level));
        assertSame(a, first.getChild(0));
        assertSame(b, second.getChild(0));
    }

    @Test void coldSceneLoadResumesAfterEachNestedModel() throws IOException {
        var exporter = BinaryExporter.getInstance();
        var key = new ModelKey("tower.j3o");
        exporter.save(new Node("Roof"), root.resolve(key.getName()).toFile());
        var block = new Node("Block");
        block.attachChild(new AssetLinkNode(key));
        block.attachChild(new Node("Road"));
        var blockKey = new ModelKey("block.j3o");
        exporter.save(block, root.resolve(blockKey.getName()).toFile());
        var scene = new SceneNode();
        scene.attachChild(new AssetLinkNode(blockKey));
        scene.attachChild(new AssetLinkNode(key));
        scene.attachChild(new AssetLinkNode(blockKey));
        scene.attachChild(new Node("Last sibling"));
        exporter.save(scene, root.resolve("level.j3s").toFile());

        // Use the editor's actual asset loader with no models cached, including the outer scene.
        var assets = new DesktopAssetManager();
        assets.registerLocator(root.toString(), FileLocator.class);
        SceneLoader.register(assets);
        var loaded = (SceneNode) assets.loadAsset(new ModelKey("level.j3s"));
        assertEquals(4, loaded.getQuantity());
        assertEquals("Last sibling", loaded.getChild(3).getName());
        for (int i : new int[]{0, 2}) {
            var instance = (AssetLinkNode) loaded.getChild(i);
            assertNotNull(instance.getChild("Roof"));
            assertNotNull(instance.getChild("Road"));
        }
        assertNotNull(((AssetLinkNode) loaded.getChild(1)).getChild("Roof"));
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
