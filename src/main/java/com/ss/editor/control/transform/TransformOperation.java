package com.ss.editor.control.transform;

import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.model.undo.EditorOperation;
import com.ss.editor.model.undo.UndoableEditor;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;

/** Replay exact local poses, independent of subsequent tool, pivot and snapping settings. */
public record TransformOperation(TransformBatch batch) implements EditorOperation {
    @Override public void undo(UndoableEditor editor) { apply(editor, false); }
    @Override public void redo(UndoableEditor editor) { apply(editor, true); }

    private void apply(UndoableEditor editor, boolean forward) {
        var scene = (AbstractSceneFileEditor<?, ?, ?, ?>) editor;
        ExecutorManager.getInstance().addEditorThreadTask(() -> {
            batch.apply(forward);
            scene.notifyTransformed(batch.targets().getFirst());
        });
    }
}
