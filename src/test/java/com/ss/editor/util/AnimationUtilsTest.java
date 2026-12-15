package com.ss.editor.util;

import com.jme3.animation.Animation;
import com.jme3.animation.BoneTrack;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation")
class AnimationUtilsTest {
    private static Animation clip(boolean scaled) {
        var clip = new Animation("source", 3);
        Vector3f[] positions = {new Vector3f(), new Vector3f(1, 0, 0), new Vector3f(2, 0, 0), new Vector3f(3, 0, 0)};
        Quaternion[] rotations = {new Quaternion(), new Quaternion(), new Quaternion(), new Quaternion()};
        float[] times = {0, .5f, 1, 3};
        clip.addTrack(scaled ? new BoneTrack(7, times, positions, rotations, positions)
                : new BoneTrack(7, times, positions, rotations));
        return clip;
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void dialogEndFrameIsInclusiveAndIrregularKeysRetainTheirTiming(boolean scaled) {
        var source = clip(scaled);
        var sub = AnimationUtils.extractAnimation(source, "Turn", 1, 3);
        var track = (BoneTrack) sub.getTracks()[0];
        assertEquals(7, track.getTargetBoneIndex());
        assertEquals("Turn", sub.getName());
        assertEquals(2.5f, sub.getLength());
        assertArrayEquals(new float[]{0, .5f, 2.5f}, track.getTimes());
        assertEquals(3, track.getTranslations()[2].x);
        if (scaled) assertEquals(3, track.getScales()[2].x);
        else assertNull(track.getScales());
        assertEquals(4, AnimationUtils.getFrameCount(source));
    }

    @ParameterizedTest @CsvSource({"-1, 1", "0, 4", "1, 1", "2, 1"})
    void rejectsInvalidIntervals(int first, int last) {
        var source = clip(true);
        assertThrows(IllegalArgumentException.class, () -> AnimationUtils.extractAnimation(source, "A", first, last));
    }

    @Test void noBonesCannotBeExtracted() {
        var empty = new Animation("Empty", 0);
        assertEquals(-1, AnimationUtils.getFrameCount(empty));
        assertThrows(IllegalArgumentException.class, () -> AnimationUtils.extractAnimation(empty, "A", 0, 1));
    }
}
