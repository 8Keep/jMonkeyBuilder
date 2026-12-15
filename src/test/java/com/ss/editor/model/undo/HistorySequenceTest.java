package com.ss.editor.model.undo;

import java.util.ArrayList;
import java.util.Random;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class HistorySequenceTest {
    @ParameterizedTest @ValueSource(ints = {1, 2, 8, 64})
    void compareWithDocumentSnapshotsAcrossBranchingAndEviction(int capacity) {
        var random = new Random(14370 + capacity);
        var history = new EditHistory<Integer>(capacity);
        var snapshots = new ArrayList<Integer>();
        snapshots.add(0);
        int saved = 0;
        int cursor = 0;
        for (int change = 1; change <= 5000; change++) {
            var replay = new ArrayList<Integer>();
            switch (random.nextInt(6)) {
                case 0, 1 -> {
                    history.undo(replay::add);
                    if (cursor == 0) assertTrue(replay.isEmpty());
                    else assertEquals(snapshots.get(cursor--), replay.getFirst());
                }
                case 2 -> {
                    history.redo(replay::add);
                    if (cursor + 1 == snapshots.size()) assertTrue(replay.isEmpty());
                    else assertEquals(snapshots.get(++cursor), replay.getFirst());
                }
                case 3 -> {
                    history.markSaved();
                    saved = snapshots.get(cursor);
                }
                default -> {
                    history.record(change);
                    snapshots.subList(cursor + 1, snapshots.size()).clear();
                    snapshots.add(change);
                    if (cursor == capacity) snapshots.removeFirst();
                    else cursor++;
                }
            }
            assertEquals(snapshots.get(cursor) != saved, history.isDirty(), "after operation " + change);
        }
    }
}
