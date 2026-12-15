package com.ss.editor.model.scene;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.ss.editor.control.transform.TransformBatch;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.model.undo.EditorOperation;
import com.ss.editor.model.undo.UndoableEditor;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;

/** A reversible set of child-list changes. Indices refer to the complete before and after lists. */
public final class HierarchyEdit implements EditorOperation {
    private record Slot(Node parent, Spatial child, int index) {
        Slot(Spatial child) {
            this(child.getParent(), child, child.getParent().getChildIndex(child));
        }
    }

    private final List<Slot> before;
    private final List<Slot> after;

    private HierarchyEdit(List<Slot> before, List<Slot> after) {
        this.before = before;
        this.after = after;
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

    private static void restoreLayers(Spatial source, Spatial copy) {
        SceneLayer.setLayer(SceneLayer.getLayer(source), copy);
        if (source instanceof Node a && copy instanceof Node b) {
            for (int i = 0; i < a.getQuantity(); i++) restoreLayers(a.getChild(i), b.getChild(i));
        }
    }

    @Override public void redo(UndoableEditor editor) { change(editor, true); }
    @Override public void undo(UndoableEditor editor) { change(editor, false); }

    private void change(UndoableEditor editor, boolean forward) {
        var scene = (AbstractSceneFileEditor<?, ?, ?, ?>) editor;
        try {
            ExecutorManager.getInstance().onRenderThread(() -> {
                apply(forward);
                return null;
            });
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        var removed = forward ? before : after;
        var added = forward ? after : before;
        scene.selectObjects(List.of());
        removed.reversed().forEach(slot -> scene.notifyRemovedChild(slot.parent, slot.child));
        added.forEach(slot -> scene.notifyAddedChild(slot.parent, slot.child, slot.index));
        scene.selectObjects(added.stream().map(Slot::child).toList());
    }

    void apply(boolean forward) {
        var removed = forward ? before : after;
        var added = forward ? after : before;
        var counts = new IdentityHashMap<Node, Integer>();
        for (var slot : removed) {
            if (slot.parent.getChildIndex(slot.child) != slot.index) throw new IllegalStateException("Hierarchy changed");
            counts.computeIfAbsent(slot.parent, Node::getQuantity);
            counts.merge(slot.parent, -1, Integer::sum);
        }
        for (var slot : added) {
            int count = counts.computeIfAbsent(slot.parent, Node::getQuantity);
            if (slot.index < 0 || slot.index > count || slot.child.getParent() != null) {
                throw new IllegalStateException("Cannot insert " + slot.child.getName());
            }
            counts.put(slot.parent, count + 1);
        }
        removed.reversed().forEach(slot -> slot.parent.detachChildAt(slot.index));
        added.forEach(slot -> slot.parent.attachChildAt(slot.child, slot.index));
    }
}
