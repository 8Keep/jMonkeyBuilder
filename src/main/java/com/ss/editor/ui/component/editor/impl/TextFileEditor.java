package com.ss.editor.ui.component.editor.impl;

import com.ss.editor.Messages;
import com.ss.editor.ui.component.editor.EditorDescription;
import com.ss.editor.ui.component.editor.EditorRegistry;
import com.ss.editor.ui.css.CSSClasses;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Plain text editor. Original implementation by JavaSaBr. */
public final class TextFileEditor extends AbstractTextEditor {
    public static final EditorDescription DESCRIPTION = new EditorDescription();

    static {
        DESCRIPTION.setConstructor(TextFileEditor::new);
        DESCRIPTION.setEditorName(Messages.TEXT_FILE_EDITOR_NAME);
        DESCRIPTION.setEditorId(TextFileEditor.class.getSimpleName());
        DESCRIPTION.addExtension(EditorRegistry.ALL_FORMATS);
    }

    private TextArea area;

    @Override
    protected void createContent(VBox root) {
        area = new TextArea();
        area.textProperty().addListener((property, oldText, newText) -> textChanged(newText));
        area.getStyleClass().add(CSSClasses.TRANSPARENT_TEXT_AREA);
        VBox.setVgrow(area, Priority.ALWAYS);
        root.getChildren().add(area);
    }

    @Override protected String text() { return area.getText(); }
    @Override protected void replaceText(String text) { area.setText(text); }
    @Override public EditorDescription getDescription() { return DESCRIPTION; }
}
