package com.ss.editor.model;

import com.jme3.math.Vector3f;
import java.io.Serializable;

/** Immutable orbit camera bookmark. No references into the active scene graph are retained. */
public record CameraPose(float x, float y, float z, float horizontal, float vertical, float distance)
        implements Serializable {
    public Vector3f center() {
        return new Vector3f(x, y, z);
    }

    public static CameraPose capture(Vector3f target, EditorCamera camera) {
        return new CameraPose(target.x, target.y, target.z, camera.getHorizontalRotation(),
                camera.getVerticalRotation(), camera.getTargetDistance());
    }
}
