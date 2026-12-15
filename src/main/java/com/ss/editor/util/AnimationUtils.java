package com.ss.editor.util;

import com.jme3.animation.AnimControl;
import com.jme3.animation.Animation;
import com.jme3.animation.BoneTrack;
import com.jme3.animation.Track;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.ss.editor.annotation.FromAnyThread;
import java.util.ArrayList;
import org.jetbrains.annotations.NotNull;

/**
 * The utility class to work with animations.
 *
 * @author JavaSaBr
 */
public class AnimationUtils {

    /**
     * Extract an animation from a source animation.
     *
     * @param source     the source animation.
     * @param newName    the new name of a sub animation.
     * @param startFrame the start frame.
     * @param endFrame   the end frame.
     * @return the new sub animation.
     */
    @NotNull
    @FromAnyThread
    public static Animation extractAnimation(@NotNull final Animation source, @NotNull final String newName,
                                             final int startFrame, final int endFrame) {

        if (startFrame < 0 || endFrame <= startFrame || endFrame >= getFrameCount(source)) {
            throw new IllegalArgumentException("Choose two distinct, ordered frames within all bone tracks.");
        }
        var tracks = new ArrayList<Track>();
        float length = 0;
        for (Track sourceTrack : source.getTracks()) {
            if (sourceTrack instanceof BoneTrack bone) {
                var extracted = extractBoneTrack(bone, startFrame, endFrame);
                length = Math.max(length, extracted.getLength());
                tracks.add(extracted);
            }
        }
        var result = new Animation(newName, length);
        result.setTracks(tracks.toArray(Track[]::new));
        return result;
    }

    /** The dialog exposes both endpoints, including the last key. Track spacing need not be uniform. */
    private static BoneTrack extractBoneTrack(BoneTrack source, int start, int end) {
        int size = end - start + 1;
        float[] times = new float[size];
        var translations = new Vector3f[size];
        var rotations = new Quaternion[size];
        var originalTimes = source.getTimes();
        var originalTranslations = source.getTranslations();
        var originalRotations = source.getRotations();
        var originalScales = source.getScales();
        var scales = originalScales == null ? null : new Vector3f[size];
        for (int i = 0; i < size; i++) {
            times[i] = originalTimes[start + i] - originalTimes[start];
            translations[i] = originalTranslations[start + i].clone();
            rotations[i] = originalRotations[start + i].clone();
            if (scales != null) scales[i] = originalScales[start + i].clone();
        }
        return scales == null
                ? new BoneTrack(source.getTargetBoneIndex(), times, translations, rotations)
                : new BoneTrack(source.getTargetBoneIndex(), times, translations, rotations, scales);
    }

    /**
     * Change the name of an animation.
     *
     * @param control   the animation controller.
     * @param animation the animation.
     * @param oldName   the old name.
     * @param newName   the new name.
     */
    @FromAnyThread
    public static void changeName(@NotNull final AnimControl control, @NotNull final Animation animation,
                                  @NotNull final String oldName, @NotNull final String newName) {
        if (control.getAnim(oldName) != animation || !oldName.equals(animation.getName())) {
            throw new IllegalArgumentException("Unknown animation " + oldName);
        }
        if (oldName.equals(newName)) return;
        if (control.getAnim(newName) != null) {
            throw new IllegalArgumentException("Duplicate animation " + newName);
        }
        control.removeAnim(animation);
        animation.setName(newName);
        control.addAnim(animation);
    }

    /**
     * Get frame count of an animation/
     *
     * @param animation the animation.
     * @return the frame count or -1.
     */
    @FromAnyThread
    public static int getFrameCount(@NotNull final Animation animation) {

        int min = Integer.MAX_VALUE;

        final Track[] tracks = animation.getTracks();
        for (final Track track : tracks) {
            if (track instanceof BoneTrack) {
                min = Math.min(min, ((BoneTrack) track).getTimes().length);
            }
        }

        return min == Integer.MAX_VALUE ? -1 : min;
    }

    /**
     * Get a free name to make an animation.
     *
     * @param control the animation controller.
     * @param base    the base name.
     * @return the free name.
     */
    @NotNull
    @FromAnyThread
    public static String findFreeName(@NotNull final AnimControl control, @NotNull final String base) {
        if (control.getAnim(base) == null) return base;

        int i = 1;

        while (control.getAnim(base + "_" + i) != null) {
            i++;
        }

        return base + "_" + i;
    }
}
