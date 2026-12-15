package com.ss.editor.control.transform;

/** Distances in scene units, angles in degrees and scale increments relative to 1. */
public record SnapSettings(boolean enabled, float move, float degrees, float scale) implements java.io.Serializable {
    public static final SnapSettings DEFAULT = new SnapSettings(false, 1, 15, .1f);

    public SnapSettings {
        if (!positive(move) || !positive(degrees) || !positive(scale)) {
            throw new IllegalArgumentException("Snap increments must be positive, finite numbers.");
        }
    }

    private static boolean positive(float value) {
        return Float.isFinite(value) && value > 0;
    }

    public SnapSettings toggle() {
        return new SnapSettings(!enabled, move, degrees, scale);
    }

    public float distance(float value) { return enabled ? nearest(value, move) : value; }
    public float angle(float value) { return enabled ? nearest(value, degrees) : value; }
    public float factor(float value) { return enabled ? 1 + nearest(value - 1, scale) : value; }

    // Round halfway away from zero in both directions.
    public static float nearest(float value, float step) {
        return (float) Math.copySign(Math.floor(Math.abs((double) value / step) + .5) * step, value);
    }
}
