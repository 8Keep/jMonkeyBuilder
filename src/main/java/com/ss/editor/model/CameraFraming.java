package com.ss.editor.model;

import com.jme3.bounding.BoundingBox;
import com.jme3.bounding.BoundingSphere;
import com.jme3.bounding.BoundingVolume;
import com.jme3.renderer.Camera;

/** Fit the bounding sphere in the narrower dimension of a perspective frustum. */
public final class CameraFraming {
    private CameraFraming() {}

    public static float distance(Camera camera, BoundingVolume bounds) {
        double radius = switch (bounds) {
            case BoundingBox box -> box.getExtent(null).length();
            case BoundingSphere sphere -> sphere.getRadius();
            default -> throw new IllegalArgumentException("Unsupported bound " + bounds.getType());
        };
        double near = camera.getFrustumNear();
        double extent = Math.min(camera.getFrustumTop(), camera.getFrustumRight());
        double distance = radius * 1.1 * Math.hypot(near, extent) / extent;
        return (float) Math.max(near + radius, distance);
    }
}
