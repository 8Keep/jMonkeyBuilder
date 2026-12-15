package com.ss.editor;

import com.jme3.math.Vector3f;
import com.ss.editor.play.PlaySession;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.function.Consumer;

/** Wait on actual acknowledgements from the second JVM, never an assumed startup delay. */
final class PlaySmoke {
    private int step;
    private long pausedAt;
    private byte[] saved;

    boolean advance(SceneFileEditor editor, Consumer<String> command) throws IOException {
        var session = editor.playSession();
        if (session.state() == PlaySession.State.FAILED) throw new AssertionError("Preview exited with failure");
        switch (step) {
            case 0 -> {
                saved = Files.readAllBytes(editor.getEditFile());
                editor.transform(batch -> batch.translate(Vector3f.UNIT_Y));
                if (!editor.isDirty()) throw new AssertionError("Expected a pending transform");
                command.accept("Play or stop scene");
            }
            case 1 -> {
                if (session.state() != PlaySession.State.RUNNING) return false;
                command.accept("Pause or resume play");
            }
            case 2 -> {
                if (session.state() != PlaySession.State.PAUSED) return false;
                pausedAt = session.frame();
                command.accept("Step paused scene");
            }
            case 3 -> {
                if (session.frame() == pausedAt) return false;
                if (session.frame() != pausedAt + 1 || session.state() != PlaySession.State.PAUSED) {
                    throw new AssertionError("Step must advance exactly one tick");
                }
                // Three presses can arrive in one input poll. Each must advance the simulation.
                for (int i = 0; i < 3; i++) command.accept("Step paused scene");
            }
            case 4 -> {
                if (session.frame() < pausedAt + 4) return false;
                if (session.frame() != pausedAt + 4 || session.state() != PlaySession.State.PAUSED) {
                    throw new AssertionError("Queued steps must advance exactly three ticks");
                }
                command.accept("Pause or resume play");
            }
            case 5 -> {
                if (session.state() != PlaySession.State.RUNNING || session.frame() <= pausedAt + 4) return false;
                command.accept("Play or stop scene");
            }
            case 6 -> {
                if (session.active()) return false;
                if (!editor.isDirty() || !Arrays.equals(saved, Files.readAllBytes(editor.getEditFile()))
                        || editor.getCurrentModel().getChild("Cube").getLocalTranslation().y != 1) {
                    throw new AssertionError("Play modified the authoring scene");
                }
                editor.undo();
                if (editor.isDirty()) throw new AssertionError("Play changed undo history");
                System.out.println("Verified isolated play, pause, single step, resume, stop and unsaved document");
                return true;
            }
            default -> throw new AssertionError(step);
        }
        step++;
        return false;
    }
}
