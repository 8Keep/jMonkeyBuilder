package com.ss.editor.util;

import com.jme3.export.binary.BinaryExporter;
import com.jme3.scene.Spatial;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/** Preserve each spatial's original culling policy while its layer is hidden. */
public final class LayerVisibility {
    private static final Map<Spatial, Spatial.CullHint> HIDDEN = new WeakHashMap<>();

    private LayerVisibility() {}

    public static synchronized void setVisible(Spatial spatial, boolean visible) {
        if (visible) {
            var original = HIDDEN.remove(spatial);
            if (original != null) spatial.setCullHint(original);
        } else {
            HIDDEN.putIfAbsent(spatial, spatial.getLocalCullHint());
            spatial.setCullHint(Spatial.CullHint.Always);
        }
    }

    public static synchronized boolean isVisible(Spatial spatial) {
        return !HIDDEN.containsKey(spatial);
    }

    /** A clone inherits the temporary Always hint. Preserve the original policy for later unhide/export. */
    public static synchronized void copyVisibility(Spatial original, Spatial copy) {
        var hint = HIDDEN.get(original);
        if (hint != null) HIDDEN.put(copy, hint);
    }

    /** Editor layer visibility must never overwrite a model's actual culling policy. */
    public static synchronized void export(Spatial model, OutputStream out) throws IOException {
        var hidden = new ArrayList<Spatial>();
        try {
            model.depthFirstTraversal(spatial -> {
                var hint = HIDDEN.get(spatial);
                if (hint != null) {
                    hidden.add(spatial);
                    spatial.setCullHint(hint);
                }
            });
            BinaryExporter.getInstance().save(model, out);
        } finally {
            hidden.forEach(spatial -> spatial.setCullHint(Spatial.CullHint.Always));
        }
    }
}
