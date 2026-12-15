package com.ss.editor.util;

import com.jme3.texture.Image;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Track image identity, since equality depends on mutable pixel data. */
public final class TextureEdits {
    private static final List<TextureEdits> HISTORIES = new ArrayList<>();

    private final WeakReference<Image> image;
    private long sequence;
    private long current;
    private long saved;

    private TextureEdits(Image image) {
        this.image = new WeakReference<>(image);
    }

    private static TextureEdits find(Image image) {
        HISTORIES.removeIf(edit -> edit.image.refersTo(null));
        for (var edit : HISTORIES) {
            if (edit.image.refersTo(image)) return edit;
        }
        return null;
    }

    /** A paint command keeps this token through undo and redo. Two edits at equal depth can differ. */
    public static synchronized Stroke stroke(Image image) {
        var history = find(image);
        if (history == null) {
            history = new TextureEdits(image);
            HISTORIES.add(history);
        }
        return new Stroke(history);
    }

    public static final class Stroke {
        private final TextureEdits history;
        private long before;
        private long after;

        private Stroke(TextureEdits history) {
            this.history = history;
        }

        public void applied(boolean forward) {
            synchronized (TextureEdits.class) {
                // The render queue may still contain earlier strokes when a command is constructed.
                if (after == 0) {
                    before = history.current;
                    after = ++history.sequence;
                }
                history.current = forward ? after : before;
            }
        }
    }

    public static synchronized boolean isDirty(Image image) {
        var edit = find(image);
        return edit != null && edit.current != edit.saved;
    }

    public static synchronized void saved(Image image) {
        var edit = find(image);
        if (edit != null) edit.saved = edit.current;
    }
}
