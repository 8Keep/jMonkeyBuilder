package com.ss.editor.model.scene;

import com.jme3.math.Transform;
import com.jme3.math.Vector3f;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.ss.editor.control.transform.TransformBatch;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.util.LayerVisibility;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;

/** A reversible set of child-list changes. Indices refer to the complete before and after lists. */
public final class HierarchyEdit {
    /** Capture the selection on the render thread, before another operation changes the parents. */
    public record Change(List<Slot> removed, List<Slot> added, boolean rearranged, List<Spatial> selection) {}

    public record Slot(Node parent, Spatial child, int index, Transform pose) {
        Slot(Node parent, Spatial child, int index) {
            this(parent, child, index, child.getLocalTransform().clone());
        }

        Slot(Spatial child) {
            this(child.getParent(), child, child.getParent().getChildIndex(child));
        }
    }

    private final List<Slot> before;
    private final List<Slot> after;

    private HierarchyEdit(List<Slot> before, List<Slot> after) {
        this.before = List.copyOf(before);
        this.after = List.copyOf(after);
    }

    private static List<Slot> original(List<Spatial> targets) {
        if (targets.isEmpty()) throw new IllegalArgumentException("Select one or more objects.");
        return TransformBatch.roots(targets).stream().map(Slot::new)
                .sorted(Comparator.comparingInt(Slot::index)).toList();
    }

    public static HierarchyEdit remove(List<Spatial> targets) {
        return new HierarchyEdit(original(targets), List.of());
    }

    public static HierarchyEdit insert(Node parent, Spatial child) {
        return new HierarchyEdit(List.of(), List.of(new Slot(parent, child, 0)));
    }

    public static HierarchyEdit replace(List<Spatial> targets, Spatial replacement) {
        var before = original(targets);
        var first = before.getFirst();
        if (before.stream().anyMatch(slot -> slot.parent != first.parent)) {
            throw new IllegalArgumentException("Choose siblings in the same parent.");
        }
        return new HierarchyEdit(before, List.of(new Slot(first.parent, replacement, first.index)));
    }

    public static HierarchyEdit duplicate(List<Spatial> targets) {
        var copies = new ArrayList<Slot>();
        var offsets = new IdentityHashMap<Node, Integer>();
        for (var source : original(targets)) {
            var copy = source.child.clone(true);
            copy.setName((source.child.getName() == null ? "Object" : source.child.getName()) + " copy");
            restoreLayers(source.child, copy);
            int offset = offsets.merge(source.parent, 1, Integer::sum);
            copies.add(new Slot(source.parent, copy, source.index + offset));
        }
        return new HierarchyEdit(List.of(), copies);
    }

    public static boolean siblings(List<Spatial> targets) {
        if (targets.isEmpty()) return false;
        var parent = targets.getFirst().getParent();
        return parent != null && targets.stream().allMatch(item -> item.getParent() == parent);
    }

    /** Insert a pivot at the mean of the sibling origins. Keep the live children and their references. */
    public static HierarchyEdit group(List<Spatial> targets) {
        if (!siblings(targets)) throw new IllegalArgumentException("Select objects with the same parent.");
        var before = original(targets);
        var first = before.getFirst();
        var group = new Node(Primitive.uniqueName(first.parent, "Group"));
        var center = new Vector3f();
        for (var slot : before) center.addLocal(slot.pose.getTranslation());
        center.divideLocal(before.size());
        group.setLocalTranslation(center);
        var after = new ArrayList<Slot>();
        after.add(new Slot(first.parent, group, first.index));
        for (var child : before) {
            var pose = child.pose.clone();
            pose.getTranslation().subtractLocal(center);
            after.add(new Slot(group, child.child, after.size() - 1, pose));
        }
        return new HierarchyEdit(before, after);
    }

    /** An ungroup operation must not silently discard behavior, render state or metadata. */
    public static boolean canUngroup(Spatial item) {
        return item != null && item.getClass() == Node.class && item.getParent() != null
                && ((Node) item).getQuantity() > 0 && item.getNumControls() == 0
                && item.getLocalLightList().size() == 0 && item.getUserDataKeys().isEmpty()
                && item.getLocalCullHint() == Spatial.CullHint.Inherit
                && item.getLocalBatchHint() == Spatial.BatchHint.Inherit
                && item.getLocalQueueBucket() == com.jme3.renderer.queue.RenderQueue.Bucket.Inherit
                && item.getLocalShadowMode() == com.jme3.renderer.queue.RenderQueue.ShadowMode.Inherit
                && item.getLocalMatParamOverrides().isEmpty();
    }

    public static HierarchyEdit ungroup(Node group) {
        if (!canUngroup(group)) throw new IllegalArgumentException("Choose a plain group with children.");
        var before = new ArrayList<Slot>();
        var after = new ArrayList<Slot>();
        var wrapper = new Slot(group);
        before.add(wrapper);
        for (var child : group.getChildren()) {
            before.add(new Slot(child));
            after.add(relativeTo(child, wrapper.parent, wrapper.index + after.size()));
        }
        return new HierarchyEdit(before, after);
    }

    public static HierarchyEdit reparent(List<Spatial> targets, Node destination) {
        if (destination instanceof AssetLinkNode) throw new IllegalArgumentException("Unpack the prefab first.");
        var before = original(targets);
        var after = new ArrayList<Slot>();
        for (var child : before) {
            for (Spatial item = destination; item != null; item = item.getParent()) {
                if (item == child.child) throw new IllegalArgumentException("Cannot move an object into its own subtree.");
            }
            after.add(relativeTo(child.child, destination, after.size()));
        }
        return new HierarchyEdit(before, after);
    }

    /** Invert jME's component-wise transform composition, including rotated non-uniform parents. */
    private static Slot relativeTo(Spatial child, Node parent, int index) {
        var scale = parent.getWorldScale();
        if (scale.x == 0 || scale.y == 0 || scale.z == 0) {
            throw new IllegalArgumentException("Cannot place objects under a zero-scale parent.");
        }
        var location = parent.worldToLocal(child.getWorldTranslation(), new Vector3f());
        var orientation = parent.getWorldRotation().inverse().mult(child.getWorldRotation()).normalizeLocal();
        var size = child.getWorldScale().divide(scale);
        if (!Vector3f.isValidVector(location) || !Vector3f.isValidVector(size) || !Float.isFinite(orientation.norm())) {
            throw new IllegalArgumentException("Invalid transform under the destination parent.");
        }
        return new Slot(parent, child, index, new Transform(location, orientation, size));
    }

    private static void restoreLayers(Spatial source, Spatial copy) {
        SceneLayer.setLayer(SceneLayer.getLayer(source), copy);
        LayerVisibility.copyVisibility(source, copy);
        if (source instanceof Node a && copy instanceof Node b) {
            for (int i = 0; i < a.getQuantity(); i++) restoreLayers(a.getChild(i), b.getChild(i));
        }
    }

    /** Validate both sides before mutation. Report changes in the order the tree must observe them. */
    public Change apply(boolean forward) {
        var removed = forward ? before : after;
        var added = forward ? after : before;
        var counts = new IdentityHashMap<Node, Integer>();
        var moving = new IdentityHashMap<Spatial, Node>();
        for (var slot : removed) {
            moving.put(slot.child, slot.parent);
            if (slot.parent.getChildIndex(slot.child) != slot.index) throw new IllegalStateException("Hierarchy changed");
            counts.computeIfAbsent(slot.parent, Node::getQuantity);
            counts.merge(slot.parent, -1, Integer::sum);
        }
        boolean rearranged = false;
        for (var slot : added) {
            boolean movingChild = moving.containsKey(slot.child);
            rearranged |= movingChild;
            int count = counts.computeIfAbsent(slot.parent, Node::getQuantity);
            if (slot.index < 0 || slot.index > count || slot.child.getParent() != moving.get(slot.child)) {
                throw new IllegalStateException("Cannot insert " + slot.child.getName());
            }
            counts.put(slot.parent, count + 1);
        }
        removed.reversed().forEach(slot -> slot.parent.detachChildAt(slot.index));
        for (var slot : added) {
            if (moving.containsKey(slot.child)) slot.child.setLocalTransform(slot.pose);
            slot.parent.attachChildAt(slot.child, slot.index);
        }
        var inserted = added.stream().map(Slot::child).toList();
        return new Change(removed.reversed(), added, rearranged, rearranged ? TransformBatch.roots(inserted) : inserted);
    }
}
