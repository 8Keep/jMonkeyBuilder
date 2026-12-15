package com.ss.editor.ui.component.editor.area;

import com.ss.editor.Editor;
import com.ss.editor.JFXApplication;
import com.ss.editor.file.AtomicFiles.Revision;
import com.ss.editor.file.ProjectPaths;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.file.converter.FileConverterRegistry;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.manager.FileIconManager;
import com.ss.editor.manager.WorkspaceManager;
import com.ss.editor.state.editor.EditorAppState;
import com.ss.editor.ui.component.ScreenComponent;
import com.ss.editor.ui.component.creator.FileCreatorRegistry;
import com.ss.editor.ui.component.editor.EditorDescription;
import com.ss.editor.ui.component.editor.EditorRegistry;
import com.ss.editor.ui.component.editor.FileEditor;
import com.ss.editor.ui.css.CSSIds;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.*;
import com.ss.editor.util.EditorUtil;
import com.ss.rlib.logging.Logger;
import com.ss.rlib.logging.LoggerManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;

import static com.ss.editor.manager.FileIconManager.DEFAULT_FILE_ICON_SIZE;

/** Owns document tabs on the FX thread. Tab order is the authoritative list of open files. */
public final class EditorAreaComponent extends TabPane implements ScreenComponent {
    public static final String ID = "EditorAreaComponent";
    private static final Logger LOGGER = LoggerManager.getLogger(EditorAreaComponent.class);
    private final WorkspaceManager workspaces = WorkspaceManager.getInstance();
    private final ExecutorManager tasks = ExecutorManager.getInstance();
    private final EditorRegistry registry = EditorRegistry.getInstance();
    private final JFXApplication application = JFXApplication.getInstance();
    private final Set<Path> opening = new HashSet<>();
    private int generation;
    private boolean switching;

    public EditorAreaComponent() {
        setId(CSSIds.EDITOR_AREA_COMPONENT);
        getTabs().addListener(this::tabsChanged);
        getSelectionModel().selectedItemProperty().addListener((property, previous, next) ->
                select(editorOf(previous), editorOf(next)));
        var events = FXEventManager.getInstance();
        events.addEventHandler(RequestedOpenFileEvent.EVENT_TYPE, event -> {
            var request = (RequestedOpenFileEvent) event;
            open(request.getFile(), request.getDescription(), request.isNeedShow());
        });
        events.addEventHandler(RequestedCreateFileEvent.EVENT_TYPE, event -> {
            var request = (RequestedCreateFileEvent) event;
            var creator = FileCreatorRegistry.getInstance().newCreator(request.getDescription(), request.getFile());
            if (creator != null) creator.start(request.getFile());
        });
        events.addEventHandler(RequestedConvertFileEvent.EVENT_TYPE, event -> {
            var request = (RequestedConvertFileEvent) event;
            var converter = FileConverterRegistry.getInstance().newCreator(request.getDescription(), request.getFile());
            if (converter != null) converter.convert(request.getFile());
        });
        events.addEventHandler(RenamedFileEvent.EVENT_TYPE, event -> {
            var rename = (RenamedFileEvent) event;
            relocate(rename.getPrevFile(), rename.getNewFile());
        });
        events.addEventHandler(MovedFileEvent.EVENT_TYPE, event -> {
            var move = (MovedFileEvent) event;
            relocate(move.getPrevFile(), move.getNewFile());
        });
        events.addEventHandler(ChangedCurrentAssetFolderEvent.EVENT_TYPE, event -> switchWorkspace());
    }

    @Override public String getComponentId() { return ID; }
    @Override public void notifyFinishBuild() { restoreTabs(); }

    private static FileEditor editorOf(Tab tab) {
        return tab == null ? null : (FileEditor) tab.getUserData();
    }

    public FileEditor getCurrentEditor() {
        return editorOf(getSelectionModel().getSelectedItem());
    }

    private List<FileEditor> dirtyEditors() {
        return getTabs().stream().map(EditorAreaComponent::editorOf).filter(FileEditor::isDirty).toList();
    }

    public boolean saveAll() {
        return dirtyEditors().stream().allMatch(FileEditor::save);
    }

    public boolean confirmClose() {
        return confirmClose(dirtyEditors());
    }

    private boolean confirmClose(List<FileEditor> editors) {
        if (editors.isEmpty()) return true;
        var save = new ButtonType(editors.size() == 1 ? "Save" : "Save all");
        var discard = new ButtonType("Discard");
        String files = editors.stream().map(editor -> editor.getEditFile().toString())
                .collect(Collectors.joining("\n"));
        var alert = new Alert(Alert.AlertType.CONFIRMATION, files, save, discard, ButtonType.CANCEL);
        alert.setHeaderText("Save changes before closing?");
        alert.initOwner(getScene().getWindow());
        ButtonType choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        return choice == discard || (choice == save && editors.stream().allMatch(FileEditor::save));
    }

    public boolean confirmRemoval(Path path) {
        return confirmClose(dirtyEditors().stream().filter(editor -> editor.getEditFile().startsWith(path)).toList());
    }

    public void closeRemoved(Path path) {
        getTabs().removeIf(tab -> editorOf(tab).getEditFile().startsWith(path));
    }

    public void closeCurrent() {
        var current = getCurrentEditor();
        if (current == null || (current.isDirty() && !confirmClose(List.of(current)))) return;
        getTabs().remove(getSelectionModel().getSelectedItem());
    }

    public void closeAll() {
        if (confirmClose()) getTabs().clear();
    }

    private void switchWorkspace() {
        generation++;
        opening.clear();
        switching = true;
        try {
            getTabs().clear();
        } finally {
            switching = false;
        }
        restoreTabs();
    }

    private void restoreTabs() {
        var workspace = workspaces.getCurrentWorkspace();
        if (workspace == null) return;
        Path root = workspace.getAssetFolder();
        String current = workspace.getCurrentEditedFile();
        workspace.getOpenedFiles().forEach((relative, id) -> {
            Path file = root.resolve(relative).normalize();
            var description = registry.getDescription(id);
            if (description != null && file.startsWith(root) && Files.isRegularFile(file)) {
                open(file, description, relative.equals(current));
            }
        });
    }

    private void relocate(Path from, Path to) {
        var workspace = workspaces.getCurrentWorkspace();
        for (Tab tab : getTabs()) {
            var editor = editorOf(tab);
            Path before = editor.getEditFile();
            if (!before.startsWith(from)) continue;
            editor.onMoved(from, to);
            updateTitle(tab, editor);
            if (workspace != null) {
                workspace.removeOpenedFile(before);
                workspace.addOpenedFile(editor.getEditFile(), editor);
                if (editor == getCurrentEditor()) workspace.updateCurrentEditedFile(editor.getEditFile());
            }
        }
    }

    private void tabsChanged(ListChangeListener.Change<? extends Tab> change) {
        while (change.next()) {
            for (Tab removed : change.getRemoved()) {
                var editor = editorOf(removed);
                editor.onClosed();
                if (switching) continue;
                var workspace = workspaces.getCurrentWorkspace();
                if (workspace != null) workspace.removeOpenedFile(editor.getEditFile());
            }
        }
    }

    private void select(FileEditor previous, FileEditor next) {
        if (previous != null) previous.onDismissed();
        if (next != null) next.onShown();
        if (!switching) {
            var workspace = workspaces.getCurrentWorkspace();
            if (workspace != null) workspace.updateCurrentEditedFile(next == null ? null : next.getEditFile());
        }

        var detach = statesOf(previous);
        var attach = statesOf(next);
        var viewport = application.getSceneProcessor();
        application.getScene().showViewport(next == null ? null : next.viewport());
        tasks.addEditorThreadTask(() -> {
            var manager = Editor.getInstance().getStateManager();
            for (var state : detach) manager.detach(state);
            for (var state : attach) manager.attach(state);
            viewport.setEnabled(attach.length != 0);
        });
    }

    private static EditorAppState[] statesOf(FileEditor editor) {
        return editor == null ? new EditorAppState[0] : editor.getStates().toArray(EditorAppState.class);
    }

    public void open(Path file) {
        open(file, null, true);
    }

    private void open(Path file, EditorDescription description, boolean select) {
        for (Tab tab : getTabs()) {
            if (editorOf(tab).getEditFile().equals(file)) {
                if (select) getSelectionModel().select(tab);
                return;
            }
        }
        if (!opening.add(file)) return;
        int requested = generation;
        application.getScene().incrementLoading();
        // Let the overlay paint before constructing the editor controls.
        Platform.runLater(() -> {
            if (requested != generation) {
                finishOpen(file, requested);
                return;
            }
            try {
                var editor = description == null ? registry.createEditorFor(file) : registry.createEditorFor(description, file);
                if (editor == null) {
                    finishOpen(file, requested);
                    return;
                }
                tasks.supplyAsync(() -> prepare(editor, file)).whenCompleteAsync((apply, failure) -> {
                    try {
                        if (requested != generation) return;
                        if (failure != null) throw new IOException("Cannot open " + file, failure);
                        apply.run();
                        addTab(editor, select);
                    } catch (Exception | LinkageError error) {
                        editor.onClosed();
                        EditorUtil.handleException(LOGGER, this, new Exception(error));
                    } finally {
                        finishOpen(file, requested);
                    }
                }, Platform::runLater);
            } catch (Exception | LinkageError error) {
                finishOpen(file, requested);
                EditorUtil.handleException(LOGGER, this, new Exception(error));
            }
        });
    }

    private static Runnable prepare(FileEditor editor, Path file) {
        try {
            Path root = EditorConfig.getInstance().getCurrentAsset();
            if (root == null || ProjectPaths.existingFile(root, file) == null) {
                throw new IOException("Missing asset or outside the project folder " + file);
            }
            var original = Revision.read(file);
            if (!original.exists()) throw new IOException("Missing asset " + file);
            var show = editor.prepareOpen(file);
            return () -> {
                try {
                    original.verify(file);
                    show.run();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            };
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void finishOpen(Path file, int requested) {
        if (requested == generation) opening.remove(file);
        application.getScene().decrementLoading();
    }

    private void addTab(FileEditor editor, boolean select) {
        Path file = editor.getEditFile();
        var tab = new Tab();
        tab.setUserData(editor);
        tab.setContent(editor.getPage());
        tab.setGraphic(new ImageView(FileIconManager.getInstance().getIcon(file, DEFAULT_FILE_ICON_SIZE)));
        tab.setOnCloseRequest(event -> {
            if (editor.isDirty() && !confirmClose(List.of(editor))) event.consume();
        });
        updateTitle(tab, editor);
        editor.dirtyProperty().addListener(observable -> updateTitle(tab, editor));
        getTabs().add(tab);
        if (select) getSelectionModel().select(tab);
        var workspace = workspaces.getCurrentWorkspace();
        if (workspace != null) workspace.addOpenedFile(file, editor);
    }

    private static void updateTitle(Tab tab, FileEditor editor) {
        tab.setText((editor.isDirty() ? "*" : "") + editor.getFileName());
        tab.setTooltip(new Tooltip(editor.getEditFile().toString()));
    }
}
