package com.ss.editor.model.undo;

/** Receives history state only after a successful operation or save. */
public interface UndoableEditor {
    void historyChanged(boolean dirty);
}
