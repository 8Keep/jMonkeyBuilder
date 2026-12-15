package com.ss.editor.ui.component.editor.impl.scene;

import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.model.scene.HierarchyEdit;
import com.ss.editor.model.undo.EditorOperation;
import com.ss.editor.model.undo.UndoableEditor;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** Apply a graph change on jME before updating the hierarchy, layer tree and selection on FX. */
record HierarchyOperation(HierarchyEdit edit) implements EditorOperation {
    @Override public void redo(UndoableEditor editor) { change(editor, true); }
    @Override public void undo(UndoableEditor editor) { change(editor, false); }

    private void change(UndoableEditor editor, boolean forward) {
        var scene = (AbstractSceneFileEditor<?, ?, ?, ?>) editor;
        HierarchyEdit.Change diff;
        try {
            diff = ExecutorManager.getInstance().onRenderThread(() -> {
                scene.getEditorAppState().cancelDrag();
                return edit.apply(forward);
            });
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        scene.selectObjects(List.of());
        if (diff.rearranged()) {
            // Existing children still own their light, sound and physics registrations.
            scene.refreshTree();
            scene.selectObjects(diff.selection());
            return;
        }
        diff.removed().forEach(slot -> scene.notifyRemovedChild(slot.parent(), slot.child()));
        diff.added().forEach(slot -> scene.notifyAddedChild(slot.parent(), slot.child(), slot.index()));
        if (!diff.added().isEmpty()) {
            scene.selectObjects(diff.added().stream().map(HierarchyEdit.Slot::child).toList());
        }
    }
}
