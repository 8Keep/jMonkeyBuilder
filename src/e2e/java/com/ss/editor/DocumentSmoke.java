package com.ss.editor;

import com.ss.editor.config.EditorConfig;
import com.ss.editor.manager.ResourceManager;
import com.ss.editor.ui.component.editor.area.EditorAreaComponent;
import com.ss.editor.ui.component.editor.impl.TextFileEditor;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.ChangedCurrentAssetFolderEvent;
import com.ss.editor.ui.event.impl.RenamedFileEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextArea;
import javafx.stage.Window;

/** Exercise the real watcher, tab lifecycle and modal confirmation buttons on a disposable project. */
public final class DocumentSmoke {
    public static void main(String[] args) { WindowScenario.run(Documents.class); }

    public static final class Documents extends WindowScenario {
        private enum Step { OPEN, RELOAD, SECOND, DIALOGS, REOPEN }
        private Step phase = Step.OPEN;
        private EditorAreaComponent area;
        private TextFileEditor first;
        private TextArea field;
        private Path notes;
        private Path renamed;
        private Path tasks;

        @Override void prepareProject() throws Exception {
            var root = Files.createDirectory(Path.of(System.getProperty("user.home"), "Documents"));
            notes = Files.writeString(root.resolve("Notes.txt"), "first draft\n");
            tasks = Files.writeString(root.resolve("Tasks.txt"), "todo\n");
            renamed = root.resolve("Design.txt");
            area = getScene().findComponent(EditorAreaComponent.ID);
            EditorConfig.getInstance().setCurrentAsset(root);
            var change = new ChangedCurrentAssetFolderEvent();
            change.setNewAssetFolder(root);
            FXEventManager.getInstance().notify(change);
            area.open(notes);
            area.open(notes);
        }

        @Override String step() { return "documents " + phase; }

        @Override boolean checkFrame() throws Exception {
            if (!(area.getCurrentEditor() instanceof TextFileEditor editor)) return false;
            switch (phase) {
                case OPEN -> {
                    if (!ResourceManager.getInstance().indexReady().isDone()) return false;
                    if (area.getTabs().size() != 1) throw new AssertionError("Double open duplicated a tab");
                    first = editor;
                    field = (TextArea) editor.getPage().lookup(".text-area");
                    Files.writeString(notes, "\uFEFFupdated by a collaborator\r\n");
                    phase = Step.RELOAD;
                }
                case RELOAD -> {
                    if (!field.getText().equals("updated by a collaborator\n")) return false;
                    if (first.isDirty()) throw new AssertionError("Clean reload marked dirty");
                    field.setText("edited locally\n");
                    Files.move(notes, renamed);
                    var event = new RenamedFileEvent();
                    event.setPrevFile(notes);
                    event.setNewFile(renamed);
                    FXEventManager.getInstance().notify(event);
                    if (!first.getEditFile().equals(renamed) || !first.isDirty()) throw new AssertionError("Rename lost edits");
                    area.open(tasks);
                    phase = Step.SECOND;
                }
                case SECOND -> {
                    if (editor == first) return false;
                    if (area.getTabs().size() != 2) throw new AssertionError("Missing second tab");
                    var other = (TextArea) editor.getPage().lookup(".text-area");
                    other.setText("done\n");
                    Files.writeString(renamed, "incoming edits from disk");
                    Files.delete(tasks);
                    phase = Step.DIALOGS;
                    // Enter modal event loops outside the animation pulse.
                    Platform.runLater(() -> verifyConflicts(editor));
                }
                case DIALOGS -> { }
                case REOPEN -> {
                    if (!editor.getEditFile().equals(renamed)) return false;
                    var reopened = (TextArea) editor.getPage().lookup(".text-area");
                    if (editor.isDirty() || !reopened.getText().equals("edited locally\n")) {
                        throw new AssertionError("Discard changed the saved document");
                    }
                    screenshot(Path.of(System.getProperty("editor.screenshot")));
                    System.out.println("Verified watcher reload, rename, conflict resolution, recovery and discard");
                    return true;
                }
            }
            return false;
        }

        private void verifyConflicts(TextFileEditor second) {
            try {
                answer("Overwrite");
                if (!first.save() || !Files.readString(renamed).equals("\uFEFFedited locally\r\n")
                        || Files.exists(notes)) throw new AssertionError("Overwrite failed after rename");
                answer("Recreate");
                if (!area.saveAll() || !Files.readString(tasks).equals("done\n") || second.isDirty()) {
                    throw new AssertionError("Save All failed to recover the deleted file");
                }
                field.setText("unsaved\n");
                answer("Discard");
                area.closeAll();
                if (!area.getTabs().isEmpty()) throw new AssertionError("Close All left open tabs");
                phase = Step.REOPEN;
                area.open(renamed);
            } catch (Throwable error) {
                fail("Document recovery", error);
            }
        }

        private void answer(String label) {
            Platform.runLater(() -> {
                for (var window : Window.getWindows()) {
                    if (!(window.getScene().getRoot() instanceof DialogPane pane)) continue;
                    for (var type : pane.getButtonTypes()) {
                        if (type.getText().equals(label)) {
                            ((Button) pane.lookupButton(type)).fire();
                            return;
                        }
                    }
                }
                fail("Expected confirmation button " + label, null);
            });
        }
    }
}
