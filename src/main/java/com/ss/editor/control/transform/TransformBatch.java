package com.ss.editor.control.transform;

import com.jme3.bounding.BoundingVolume;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Transform;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;

/** One render-thread gesture. Every preview is evaluated from the same starting pose. */
public final class TransformBatch {
    public enum Axis {
        X(Vector3f.UNIT_X), Y(Vector3f.UNIT_Y), Z(Vector3f.UNIT_Z);
        private final Vector3f unit;
        Axis(Vector3f unit) { this.unit = unit; }
        public Vector3f direction(Quaternion orientation) { return orientation.mult(unit); }
    }

    private record Pose(Spatial target, Node parent, Transform local, Transform world) {
        Pose(Spatial target) {
            this(target, target.getParent(), target.getLocalTransform().clone(), target.getWorldTransform().clone());
        }

        Vector3f localPoint(Vector3f position) {
            if (parent == null) return position;
            var scale = parent.getWorldScale();
            if (scale.x == 0 || scale.y == 0 || scale.z == 0) {
                throw new IllegalArgumentException("Cannot transform inside a parent with zero scale.");
            }
            return parent.worldToLocal(position, new Vector3f());
        }
    }

    private final List<Pose> poses;
    private final Vector3f pivot;
    private List<Transform> result;

    public TransformBatch(Collection<Spatial> selection) {
        poses = roots(selection).stream().map(Pose::new).toList();
        if (poses.isEmpty()) throw new IllegalArgumentException("Select at least one object.");
        pivot = new Vector3f();
        for (var pose : poses) pivot.addLocal(pose.world.getTranslation());
        pivot.divideLocal(poses.size());
        result = poses.stream().map(Pose::local).toList();
    }

    /** Children inherit the motion of selected ancestors. Applying it twice would distort the group. */
    public static List<Spatial> roots(Collection<Spatial> selection) {
        var unique = new LinkedHashSet<>(selection);
        return unique.stream().filter(target -> {
            for (var parent = target.getParent(); parent != null; parent = parent.getParent()) {
                if (unique.contains(parent)) return false;
            }
            return true;
        }).toList();
    }

    public static BoundingVolume bounds(Iterable<Spatial> selection) {
        BoundingVolume bounds = null;
        for (Spatial item : selection) {
            var next = item.getWorldBound();
            if (next != null) bounds = bounds == null ? next.clone() : bounds.mergeLocal(next);
        }
        return bounds;
    }

    public Vector3f pivot() { return pivot.clone(); }
    public List<Spatial> targets() { return poses.stream().map(Pose::target).toList(); }

    public void translate(Vector3f worldDelta) {
        preview(p -> worldDelta.lengthSquared() == 0 ? p.local :
                p.local.clone().setTranslation(p.localPoint(p.world.getTranslation().add(worldDelta))));
    }

    public void rotate(Vector3f worldAxis, float degrees) {
        Quaternion rotation = new Quaternion().fromAngleAxis(degrees * FastMath.DEG_TO_RAD, worldAxis);
        preview(p -> {
            if (degrees % 360 == 0) return p.local;
            var position = rotation.mult(p.world.getTranslation().subtract(pivot)).addLocal(pivot);
            var orientation = rotation.mult(p.world.getRotation());
            if (p.parent != null) orientation = p.parent.getWorldRotation().inverse().mult(orientation);
            return p.local.clone().setTranslation(p.localPoint(position)).setRotation(orientation.normalizeLocal());
        });
    }

    /** Numeric entry applies one similarity transform to the group, then the world offset. */
    public void transform(Vector3f delta, Axis axis, float degrees, float factor) {
        if (!Float.isFinite(factor) || factor <= 0) throw new IllegalArgumentException("Scale must be positive.");
        if (factor == 1 && degrees % 360 == 0) {
            translate(delta);
            return;
        }
        var rotation = new Quaternion().fromAngleAxis(degrees * FastMath.DEG_TO_RAD, axis.unit);
        preview(p -> {
            var offset = p.world.getTranslation().subtract(pivot).multLocal(factor);
            var position = rotation.mult(offset).addLocal(pivot).addLocal(delta);
            var orientation = rotation.mult(p.world.getRotation());
            if (p.parent != null) orientation = p.parent.getWorldRotation().inverse().mult(orientation);
            return p.local.clone().setTranslation(p.localPoint(position)).setRotation(orientation.normalizeLocal())
                    .setScale(p.local.getScale().mult(factor));
        });
    }

    /** Uniform scale moves group origins. Per-axis stretch uses each local basis, avoiding shear. */
    public void scale(Axis axis, float factor) {
        if (!Float.isFinite(factor) || factor <= 0) throw new IllegalArgumentException("Scale must be positive.");
        preview(p -> {
            if (factor == 1) return p.local;
            var transform = p.local.clone();
            var scale = transform.getScale();
            if (axis != null) {
                int i = axis.ordinal();
                scale.set(i, scale.get(i) * factor);
            } else {
                scale.multLocal(factor);
                var point = p.world.getTranslation().subtract(pivot).multLocal(factor).addLocal(pivot);
                transform.setTranslation(p.localPoint(point));
            }
            return transform;
        });
    }

    public void align(float spacing) {
        preview(p -> {
            var point = p.world.getTranslation().clone();
            for (int i = 0; i < 3; i++) point.set(i, SnapSettings.nearest(point.get(i), spacing));
            return p.local.clone().setTranslation(p.localPoint(point));
        });
    }

    public void reset() { preview(p -> new Transform()); }

    private void preview(Function<Pose, Transform> compute) {
        var next = new ArrayList<Transform>(poses.size());
        for (var pose : poses) {
            var transform = compute.apply(pose);
            var rotation = transform.getRotation();
            if (!Vector3f.isValidVector(transform.getTranslation()) || !Vector3f.isValidVector(transform.getScale())
                    || !Float.isFinite(rotation.norm())) {
                throw new IllegalArgumentException("Transform exceeds the numeric range of the scene.");
            }
            next.add(transform);
        }
        result = next;
        apply(true);
    }

    public void apply(boolean forward) {
        for (int i = 0; i < poses.size(); i++) {
            var pose = poses.get(i);
            pose.target.setLocalTransform(forward ? result.get(i) : pose.local);
        }
    }

    public boolean changed() {
        for (int i = 0; i < poses.size(); i++) {
            if (!poses.get(i).local.equals(result.get(i))) return true;
        }
        return false;
    }
}
