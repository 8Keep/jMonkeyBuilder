package com.ss.editor.model.scene;

import com.jme3.asset.AssetManager;
import com.jme3.asset.ModelKey;
import com.jme3.material.MatParamOverride;
import com.jme3.math.Vector3f;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.util.clone.Cloner;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.file.ProjectPaths;
import com.ss.editor.util.LayerVisibility;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.ss.editor.control.transform.SceneEditorControl.LOADED_MODEL_KEY;

/** Prefab sources are ordinary j3o models. An instance stores the native asset key and its placement. */
public final class Prefabs {
    private Prefabs() {}

    public static AssetLinkNode create(AssetManager assets, Path root, String name, List<Spatial> siblings)
            throws IOException {
        if (siblings.isEmpty()) throw new IllegalArgumentException("Select at least one object.");
        if (name.isBlank() || name.length() > 100 || name.equals(".") || name.equals("..")
                || !name.matches("[\\p{L}\\p{N} _.-]+")) {
            throw new IllegalArgumentException("Use letters, numbers, spaces, hyphens, underscores or periods.");
        }
        var first = siblings.getFirst();
        var layer = SceneLayer.getLayer(first);
        var center = new Vector3f();
        for (var child : siblings) {
            if (child.getParent() != first.getParent() || SceneLayer.getLayer(child) != layer) {
                throw new IllegalArgumentException("Choose siblings on the same layer.");
            }
            child.depthFirstTraversal(item -> {
                var nestedLayer = SceneLayer.getLayer(item);
                if (!LayerVisibility.isVisible(item) || (nestedLayer != null && nestedLayer != layer)) {
                    throw new IllegalArgumentException("Show the entire subtree and move it to one layer before creating a prefab.");
                }
            });
            center.addLocal(child.getLocalTranslation());
        }
        center.divideLocal(siblings.size());
        var source = new Node(name);
        for (var child : siblings) {
            Spatial copy = child.clone(true);
            copy.depthFirstTraversal(spatial -> SceneLayer.setLayer(null, spatial));
            copy.setLocalTranslation(child.getLocalTranslation().subtract(center));
            source.attachChild(copy);
        }
        var key = new ModelKey("Prefabs/" + name + ".j3o");
        var target = root.resolve(key.getName());
        Files.createDirectories(target.getParent());
        ProjectPaths.checkWrite(root, target);
        Path temporary = Files.createTempFile(target.getParent(), ".jmb-save-", ".tmp");
        try {
            try (var stream = Files.newOutputStream(temporary)) {
                LayerVisibility.export(source, stream);
            }
            // Publish a new asset only. Even a racing creator keeps its own file.
            Files.move(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
        var instance = instantiate(assets, key);
        instance.setLocalTranslation(center);
        SceneLayer.setLayer(layer, instance);
        return instance;
    }

    public static AssetLinkNode instantiate(AssetManager assets, ModelKey key) {
        var instance = new AssetLinkNode(key);
        instance.setName(Path.of(key.getName()).getFileName().toString().replaceFirst("(?i)\\.j3o$", ""));
        instance.setUserData(LOADED_MODEL_KEY, true);
        instance.attachLinkedChild(assets.loadModel(key), key);
        return instance;
    }

    public static ModelKey source(AssetLinkNode instance) {
        var keys = instance.getAssetLoaderKeys();
        if (keys.size() != 1) throw new IllegalArgumentException("Choose an instance with one model source.");
        return keys.getFirst();
    }

    public static Node unpack(AssetLinkNode instance) {
        if (instance.getQuantity() == 0) throw new IllegalArgumentException("Missing prefab source.");
        if (instance.getNumControls() != 0 || instance.getLocalLightList().size() != 0) {
            throw new IllegalArgumentException("Move instance controls and lights into the source before unpacking.");
        }
        var node = new Node(instance.getName());
        node.setLocalTransform(instance.getLocalTransform());
        node.setCullHint(instance.getLocalCullHint());
        node.setBatchHint(instance.getLocalBatchHint());
        LayerVisibility.copyVisibility(instance, node);
        for (var parameter : instance.getLocalMatParamOverrides()) {
            var copy = (MatParamOverride) parameter.clone();
            var value = parameter.getValue();
            if (value instanceof Cloneable) copy.setValue(Cloner.deepClone(value));
            node.addMatParamOverride(copy);
        }
        node.setQueueBucket(instance.getLocalQueueBucket());
        node.setShadowMode(instance.getLocalShadowMode());
        for (var key : instance.getUserDataKeys()) {
            if (!key.equals(LOADED_MODEL_KEY)) node.setUserData(key, instance.getUserData(key));
        }
        instance.getChildren().forEach(child -> node.attachChild(child.clone(true)));
        return node;
    }

    private record Loaded(AssetLinkNode link, ModelKey key, Spatial child) {}

    public record Replacement(Spatial previous, Spatial current) {}

    /** Resolve all sources first so a missing model cannot leave the scene half refreshed. */
    public static List<Replacement> refresh(AssetManager assets, Node root) {
        var links = new ArrayList<AssetLinkNode>();
        collect(root, links);
        links.stream().map(Prefabs::source).distinct().forEach(assets::deleteFromCache);
        var loaded = links.stream().map(link -> {
            if (link.getQuantity() > 1) throw new IllegalArgumentException("Unexpected extra children in " + link.getName());
            ModelKey key = source(link);
            return new Loaded(link, key, assets.loadModel(key));
        }).toList();
        var replacements = new ArrayList<Replacement>();
        for (var entry : loaded) {
            // jME 3.10 clones the children and keys but clears AssetLinkNode's key-to-child map.
            // Use the actual child so refreshing a cloned or cached model cannot append duplicates.
            Spatial previous = entry.link.getQuantity() == 0 ? null : entry.link.getChild(0);
            if (previous != null) entry.link.detachLinkedChild(previous, entry.key);
            entry.link.attachLinkedChild(entry.child, entry.key);
            replacements.add(new Replacement(previous, entry.child));
        }
        return replacements;
    }

    private static void collect(Node parent, List<AssetLinkNode> links) {
        for (Spatial child : parent.getChildren()) {
            if (child instanceof AssetLinkNode link && link.getAssetLoaderKeys().size() == 1) links.add(link);
            else if (child instanceof Node node) collect(node, links);
        }
    }
}
