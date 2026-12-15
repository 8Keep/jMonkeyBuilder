package com.ss.editor.model.undo;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EditHistoryTest {
    @Test
    void equalDepthDoesNotMeanSameRevision() {
        var history = new EditHistory<String>(3);
        history.record("move");
        history.markSaved();
        history.undo(op -> assertEquals("move", op));
        assertTrue(history.isDirty());
        history.redo(op -> assertEquals("move", op));
        assertFalse(history.isDirty());
        history.undo(op -> {});
        history.record("rotate");
        assertTrue(history.isDirty());
        history.redo(op -> fail("Abandoned branch"));
        history.reset();
        assertFalse(history.isDirty());
        history.undo(op -> fail("Stale operation"));
    }

    @Test
    void failureDoesNotConsumeAnUndoOrMoveTheSavePoint() {
        var history = new EditHistory<Integer>(2);
        history.record(1);
        history.record(2);
        history.markSaved();
        history.record(3);
        assertThrows(IllegalStateException.class, () ->
                history.undo(op -> { throw new IllegalStateException(); }));
        assertTrue(history.isDirty());
        var applied = new ArrayList<Integer>();
        history.undo(applied::add);
        assertFalse(history.isDirty());
        history.undo(applied::add);
        history.undo(op -> fail("Old operation should be evicted"));
        assertEquals(java.util.List.of(3, 2), applied);
    }
}
