package com.ss.editor.preview;

import com.ss.editor.play.SceneSnapshot;
import java.util.concurrent.CompletableFuture;
import javafx.stage.Window;

/** An optional renderer takes ownership of a detached snapshot until its surface is disposed. */
public interface GameView {
    CompletableFuture<Void> show(Window owner, SceneSnapshot snapshot);
}
