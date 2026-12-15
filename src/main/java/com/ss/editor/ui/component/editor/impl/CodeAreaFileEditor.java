package com.ss.editor.ui.component.editor.impl;

import com.ss.editor.ui.css.CSSClasses;
import java.util.Collection;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.model.StyleSpans;

/** Debounce edits, tokenize immutable snapshots on a worker, and drop obsolete results. */
public abstract class CodeAreaFileEditor extends AbstractTextEditor {
    private CodeArea area;
    private PauseTransition debounce;
    private long revision;

    @Override
    protected void createContent(VBox root) {
        area = new CodeArea();
        area.getStyleClass().add(CSSClasses.TEXT_EDITOR_TEXT_AREA);
        VBox.setVgrow(area, Priority.ALWAYS);
        root.getChildren().add(area);
        debounce = new PauseTransition(Duration.millis(120));
        debounce.setOnFinished(event -> highlight(text(), revision));
        area.textProperty().addListener((property, oldText, newText) -> {
            textChanged(newText);
            revision++;
            debounce.playFromStart();
        });
    }

    protected abstract StyleSpans<? extends Collection<String>> getStyleSpans(String text);

    private void highlight(String snapshot, long version) {
        EXECUTOR_MANAGER.supplyAsync(() -> getStyleSpans(snapshot)).whenCompleteAsync((styles, error) -> {
            if (version != revision) return;
            if (error != null) LOGGER.warning(this, error);
            else area.setStyleSpans(0, styles);
        }, Platform::runLater);
    }

    @Override protected String text() { return area.getText(); }

    @Override
    protected void replaceText(String text) {
        area.replaceText(text);
        area.getUndoManager().forgetHistory();
    }

    @Override
    public void onClosed() {
        debounce.stop();
        revision++;
        super.onClosed();
    }
}
