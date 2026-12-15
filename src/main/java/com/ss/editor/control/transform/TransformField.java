package com.ss.editor.control.transform;

import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Transform;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import com.ss.editor.control.transform.TransformBatch.Axis;
import java.util.List;

/** One local inspector channel. Rotation is shown in jME Euler order, in degrees. */
public enum TransformField {
    POSITION, ROTATION, SCALE;

    public record Values(float x, float y, float z) {
        public float get(Axis axis) {
            return switch (axis) {
                case X -> x;
                case Y -> y;
                case Z -> z;
            };
        }
    }

    /** A mixed channel is NaN. With a finite value the whole selection shares that value. */
    public Values common(List<Spatial> objects) {
        var values = new Vector3f();
        var current = new Vector3f();
        float[] angles = new float[3];
        boolean first = true;
        for (var item : objects) {
            var pose = item.getLocalTransform();
            switch (this) {
                case POSITION -> current.set(pose.getTranslation());
                case SCALE -> current.set(pose.getScale());
                case ROTATION -> {
                    pose.getRotation().toAngles(angles);
                    current.set(angles[0], angles[1], angles[2]).multLocal(FastMath.RAD_TO_DEG);
                }
            }
            if (first) {
                values.set(current);
                first = false;
            } else {
                for (int i = 0; i < 3; i++) if (values.get(i) != current.get(i)) values.set(i, Float.NaN);
            }
        }
        return new Values(values.x, values.y, values.z);
    }

    Transform replace(Transform original, Axis axis, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Enter a finite value.");
        var updated = original.clone();
        int index = axis.ordinal();
        switch (this) {
            case POSITION -> updated.getTranslation().set(index, value);
            case ROTATION -> {
                float[] angles = original.getRotation().toAngles(null);
                angles[index] = value * FastMath.DEG_TO_RAD;
                updated.setRotation(new Quaternion().fromAngles(angles));
            }
            case SCALE -> updated.getScale().set(index, value);
        }
        return updated;
    }
}
