package com.ss.editor.model.undo;

import javafx.application.Platform;

/** All changes to the operation history and the dirty indicator run on the FX thread. */
public final class UndoRedoOperationControl {
    private final EditHistory<EditorOperation> history = new EditHistory<>(64);
    private final UndoableEditor editor;

    public UndoRedoOperationControl(UndoableEditor editor) {
        this.editor = editor;
    }

    public void execute(EditorOperation operation) {
        update(() -> {
            operation.redo(editor);
            history.record(operation);
        });
    }

    /** A gesture has already applied its final pose on the render thread. */
    public void recordApplied(EditorOperation operation) {
        update(() -> history.record(operation));
    }

    public void undo() {
        update(() -> history.undo(operation -> operation.undo(editor)));
    }

    public void redo() {
        update(() -> history.redo(operation -> operation.redo(editor)));
    }

    public void markSaved() {
        update(history::markSaved);
    }

    public void clear() {
        update(history::reset);
    }

    private void update(Runnable action) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> update(action));
            return;
        }
        action.run();
        editor.historyChanged(history.isDirty());
    }
}
