package com.ss.editor.util;

import com.jme3.texture.Image;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Terrain paint history relative to the last save. Image equality depends on mutable pixels. */
public final class TextureEdits {
    private static final List<TextureEdits> DIRTY = new ArrayList<>();

    private final WeakReference<Image> image;
    private int balance;

    private TextureEdits(Image image) {
        this.image = new WeakReference<>(image);
    }

    private static TextureEdits find(Image image) {
        DIRTY.removeIf(edit -> edit.image.refersTo(null));
        for (var edit : DIRTY) {
            if (edit.image.refersTo(image)) return edit;
        }
        return null;
    }

    public static synchronized void change(Image image, boolean redo) {
        var edit = find(image);
        if (edit == null) {
            edit = new TextureEdits(image);
            DIRTY.add(edit);
        }
        edit.balance += redo ? 1 : -1;
        if (edit.balance == 0) DIRTY.remove(edit);
    }

    public static synchronized boolean isDirty(Image image) {
        return find(image) != null;
    }

    public static synchronized void saved(Image image) {
        DIRTY.remove(find(image));
    }
}
