package com.ss.editor.control.transform;

import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.ss.editor.control.transform.SceneEditorControl.TransformType;
import com.ss.editor.control.transform.TransformBatch.Axis;

/** Project a fixed world-space axis once at mouse-down. Pointer coordinates are local to the 3D pane. */
public final class GizmoDrag {
    private final TransformBatch batch;
    private final TransformType tool;
    private final Axis axis;
    private final Vector3f direction;
    private final Vector2f start;
    private final Vector2f projected;
    private final Vector2f center;
    private final float orientation;
    private final float pixelsPerUnit;
    private final Vector2f previous;
    private SnapSettings previousSnap;
    private float lastAngle;
    private float angle;

    public GizmoDrag(TransformBatch batch, TransformType tool, Axis axis, Quaternion basis, Camera camera, Vector2f cursor) {
        this.batch = batch;
        this.tool = tool;
        this.axis = axis;
        direction = axis.direction(basis);
        start = cursor.clone();
        previous = cursor.clone();
        var pivot = batch.pivot();
        var screen = camera.getScreenCoordinates(pivot);
        center = new Vector2f(screen.x, screen.y);
        // Stay on the same side of the near plane even when the camera is close.
        float unit = Math.max(.0001f, camera.getLocation().distance(pivot) * .01f);
        var endpoint = camera.getScreenCoordinates(pivot.add(direction.mult(unit)));
        projected = new Vector2f(endpoint.x - screen.x, endpoint.y - screen.y);
        pixelsPerUnit = projected.length() / unit;
        projected.normalizeLocal();
        orientation = direction.dot(camera.getDirection());
        lastAngle = polar(cursor);
    }

    public TransformBatch batch() { return batch; }

    private float polar(Vector2f point) {
        return FastMath.atan2(point.y - center.y, point.x - center.x);
    }

    public void update(Vector2f cursor, SnapSettings snap) {
        // The input manager reuses the same mutable Vector2f. Copy its values, not its identity.
        if (cursor.equals(previous) && (previousSnap == null || previousSnap.equals(snap))) return;
        previous.set(cursor);
        previousSnap = snap;
        float dx = cursor.x - start.x;
        float dy = cursor.y - start.y;
        float along = projected.x * dx + projected.y * dy;
        switch (tool) {
            case MOVE_TOOL -> {
                if (pixelsPerUnit > .001f) batch.translate(direction.mult(snap.distance(along / pixelsPerUnit)));
            }
            case SCALE_TOOL -> batch.scale(axis, Math.max(.001f, snap.factor(1 + along / 120)));
            case ROTATE_TOOL -> {
                float current = polar(cursor);
                angle += FastMath.normalize(current - lastAngle, -FastMath.PI, FastMath.PI);
                lastAngle = current;
                float degrees = Math.abs(orientation) < .1f ? projected.x * dy - projected.y * dx
                        : (orientation > 0 ? -angle : angle) * FastMath.RAD_TO_DEG;
                batch.rotate(direction, snap.angle(degrees));
            }
            default -> throw new IllegalStateException("Inactive transform tool");
        }
    }

    public static Axis hitAxis(String name) {
        if (name == null) return null;
        for (Axis axis : Axis.values()) {
            String suffix = "_" + Character.toLowerCase(axis.name().charAt(0));
            if (name.contains("move" + suffix) || name.contains("scale" + suffix) || name.contains("rot" + suffix)) return axis;
        }
        return null;
    }
}
