package com.ss.editor.model.scene;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** A document's temporary visibility mask. No cull hints, layer state or asset data are modified. */
public record ViewportVisibility(Set<Spatial> hidden) implements Predicate<Spatial> {
    public static final ViewportVisibility ALL = new ViewportVisibility(Set.of());

    public ViewportVisibility {
        hidden = Set.copyOf(hidden);
    }

    @Override public boolean test(Spatial item) {
        if (hidden.isEmpty()) return true;
        for (var p = item; p != null; p = p.getParent()) {
            if (hidden.contains(p)) return false;
        }
        return true;
    }

    public ViewportVisibility hide(List<Spatial> selection) {
        var result = new HashSet<>(hidden);
        result.addAll(selection);
        return new ViewportVisibility(result);
    }

    /** Mask sibling branches on the paths to the selected roots. Newly created objects remain usable. */
    public static ViewportVisibility isolate(Spatial root, List<Spatial> selection) {
        if (selection.isEmpty()) return ALL;
        var parents = new HashSet<Node>();
        var keep = new HashSet<Spatial>(selection);
        for (var selected : selection) {
            for (var p = selected.getParent(); p != null; p = p.getParent()) {
                keep.add(p);
                if (!parents.add(p) || p == root) break;
            }
        }
        var hidden = new HashSet<Spatial>();
        for (var parent : parents) {
            for (var child : parent.getChildren()) {
                if (!keep.contains(child)) hidden.add(child);
            }
        }
        return new ViewportVisibility(hidden);
    }
}
