package com.ss.editor.model.undo;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * A revision identifies a particular edit, independent of stack depth. Undo followed by a
 * different edit must never appear clean just because it reached the old save depth.
 */
final class EditHistory<T> {
    private record Edit<T>(T value, long before, long after) {}

    private final Deque<Edit<T>> undo = new ArrayDeque<>();
    private final Deque<Edit<T>> redo = new ArrayDeque<>();
    private final int limit;
    private long sequence;
    private long current;
    private long saved;

    EditHistory(int limit) {
        if (limit < 1) throw new IllegalArgumentException("History limit must be positive");
        this.limit = limit;
    }

    void record(T value) {
        redo.clear();
        undo.push(new Edit<>(value, current, ++sequence));
        current = sequence;
        if (undo.size() > limit) undo.removeLast();
    }

    void undo(Consumer<T> apply) {
        if (undo.isEmpty()) return;
        var edit = undo.peek();
        apply.accept(edit.value());
        redo.push(undo.pop());
        current = edit.before();
    }

    void redo(Consumer<T> apply) {
        if (redo.isEmpty()) return;
        var edit = redo.peek();
        apply.accept(edit.value());
        undo.push(redo.pop());
        current = edit.after();
    }

    void reset() {
        undo.clear();
        redo.clear();
        current = ++sequence;
        markSaved();
    }

    void markSaved() {
        saved = current;
    }

    boolean isDirty() {
        return current != saved;
    }
}
