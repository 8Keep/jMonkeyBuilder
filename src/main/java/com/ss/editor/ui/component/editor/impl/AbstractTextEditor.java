package com.ss.editor.ui.component.editor.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** One UTF-8 document lifecycle shared by plain text, shader and material definition editors. */
abstract class AbstractTextEditor extends AbstractFileEditor<VBox> {
    private String savedText = "";
    private String newline;
    private boolean bom;

    protected abstract String text();
    protected abstract void replaceText(String text);

    @Override protected VBox createRoot() { return new VBox(); }
    @Override protected boolean needToolbar() { return true; }

    @Override
    protected void createToolbar(HBox toolbar) {
        toolbar.getChildren().add(createSaveAction());
    }

    protected final void textChanged(String value) {
        setDirty(!value.equals(savedText));
    }

    @Override
    public final void openFile(Path file) {
        prepareOpen(file).run();
    }

    @Override
    public final Runnable prepareOpen(Path file) {
        try {
            String content = Files.readString(file);
            return () -> {
                super.openFile(file);
                load(content);
            };
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void load(String content) {
        newline = content.contains("\r\n") ? "\r\n" : "\n";
        bom = content.startsWith("\uFEFF");
        String body = bom ? content.substring(1) : content;
        savedText = body.replace("\r\n", "\n").replace('\r', '\n');
        replaceText(savedText);
        textChanged(text());
    }

    @Override
    protected boolean reloadFromDisk() throws IOException {
        load(Files.readString(getEditFile()));
        return true;
    }

    @Override
    protected void writeFile(Path temporary) throws IOException {
        Files.writeString(temporary, (bom ? "\uFEFF" : "") + text().replace("\n", newline));
    }

    @Override
    protected void onSaved() {
        savedText = text();
    }
}
