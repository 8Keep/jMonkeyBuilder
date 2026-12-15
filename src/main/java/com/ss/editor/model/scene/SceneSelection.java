package com.ss.editor.model.scene;

import com.jme3.collision.CollisionResults;
import com.jme3.math.Ray;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.ss.editor.util.LayerVisibility;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static com.ss.editor.control.transform.SceneEditorControl.LOADED_MODEL_KEY;

/** Selection queries run on the render thread in the viewport's bottom-left coordinate system. */
public final class SceneSelection {
    private SceneSelection() {}

    public record Rectangle(float left, float bottom, float right, float top) {
        public static Rectangle between(Vector2f start, Vector2f end) {
            return new Rectangle(Math.min(start.x, end.x), Math.min(start.y, end.y),
                    Math.max(start.x, end.x), Math.max(start.y, end.y));
        }

        public boolean contains(Vector3f screen) {
            return screen.z >= 0 && screen.z <= 1 && screen.x >= left && screen.x <= right
                    && screen.y >= bottom && screen.y <= top;
        }
    }

    public static Ray ray(Camera camera, Vector2f point) {
        var origin = camera.getWorldCoordinates(point, 0);
        var direction = camera.getWorldCoordinates(point, 1).subtractLocal(origin).normalizeLocal();
        return new Ray(origin, direction);
    }

    public static Geometry pick(Spatial root, Camera camera, Vector2f point, ViewportVisibility mask) {
        var hits = new CollisionResults();
        root.collideWith(ray(camera, point), hits);
        for (var hit : hits) {
            if (mask.test(hit.getGeometry()) && visible(hit.getGeometry())) return hit.getGeometry();
        }
        return null;
    }

    public static boolean visible(Spatial item) {
        for (Spatial cursor = item; cursor != null; cursor = cursor.getParent()) {
            if (cursor.getLocalCullHint() == Spatial.CullHint.Always || !LayerVisibility.isVisible(cursor)) return false;
        }
        return true;
    }

    /** Use projected centers so enclosing surfaces (e.g. a large floor) do not win every small drag. */
    public static List<Spatial> inside(Spatial root, Camera camera, Rectangle selection) {
        var screen = new Vector3f();
        return matching(root, item -> {
            var bounds = item.getWorldBound();
            if (bounds == null) return false;
            camera.getScreenCoordinates(bounds.getCenter(), screen);
            return selection.contains(screen);
        });
    }

    public static List<Spatial> matching(Spatial root, Predicate<Spatial> filter) {
        var result = new ArrayList<Spatial>();
        if (root instanceof Node parent) {
            for (var child : parent.getChildren()) collect(child, filter, result);
        }
        return List.copyOf(result);
    }

    private static void collect(Spatial item, Predicate<Spatial> filter, List<Spatial> result) {
        if (item.getLocalCullHint() == Spatial.CullHint.Always || !LayerVisibility.isVisible(item)) return;
        if (item instanceof Geometry || item instanceof AssetLinkNode || Boolean.TRUE.equals(item.getUserData(LOADED_MODEL_KEY))) {
            if (filter.test(item)) result.add(item);
        } else if (item instanceof Node node) {
            for (var child : node.getChildren()) collect(child, filter, result);
        }
    }
}
