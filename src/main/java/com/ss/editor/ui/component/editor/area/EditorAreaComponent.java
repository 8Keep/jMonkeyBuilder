package com.ss.editor.ui.component.editor.area;

import com.ss.editor.Editor;
import com.ss.editor.JFXApplication;
import com.ss.editor.file.converter.FileConverter;
import com.ss.editor.file.converter.FileConverterDescription;
import com.ss.editor.file.converter.FileConverterRegistry;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.manager.FileIconManager;
import com.ss.editor.manager.WorkspaceManager;
import com.ss.editor.model.workspace.Workspace;
import com.ss.editor.state.editor.EditorAppState;
import com.ss.editor.ui.component.ScreenComponent;
import com.ss.editor.ui.component.creator.FileCreator;
import com.ss.editor.ui.component.creator.FileCreatorDescription;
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
import com.ss.rlib.util.StringUtils;
import com.ss.rlib.util.dictionary.ConcurrentObjectDictionary;
import com.ss.rlib.util.dictionary.DictionaryFactory;
import com.ss.rlib.util.dictionary.DictionaryUtils;
import com.ss.rlib.util.dictionary.ObjectDictionary;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.scene.control.SingleSelectionModel;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.image.ImageView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import static com.ss.editor.manager.FileIconManager.DEFAULT_FILE_ICON_SIZE;

/**
 * The component for containing editors.
 *
 * @author JavaSaBr
 */
public class EditorAreaComponent extends TabPane implements ScreenComponent {

    @NotNull
    private static final Logger LOGGER = LoggerManager.getLogger(EditorAreaComponent.class);

    /**
     * The constant COMPONENT_ID.
     */
    @NotNull
    private static final String COMPONENT_ID = "EditorAreaComponent";

    /**
     * The constant KEY_EDITOR.
     */
    @NotNull
    private static final String KEY_EDITOR = "editor";

    @NotNull
    private static final FileConverterRegistry FILE_CONVERTER_REGISTRY = FileConverterRegistry.getInstance();

    @NotNull
    private static final FileCreatorRegistry CREATOR_REGISTRY = FileCreatorRegistry.getInstance();

    @NotNull
    private static final WorkspaceManager WORKSPACE_MANAGER = WorkspaceManager.getInstance();

    @NotNull
    private static final ExecutorManager EXECUTOR_MANAGER = ExecutorManager.getInstance();

    @NotNull
    private static final FXEventManager FX_EVENT_MANAGER = FXEventManager.getInstance();

    @NotNull
    private static final EditorRegistry EDITOR_REGISTRY = EditorRegistry.getInstance();

    @NotNull
    private static final FileIconManager ICON_MANAGER = FileIconManager.getInstance();

    @NotNull
    private static final JFXApplication JFX_APPLICATION = JFXApplication.getInstance();

    @NotNull
    private static final Editor EDITOR = Editor.getInstance();

    /**
     * The tale of opened editors.
     */
    @NotNull
    private final ConcurrentObjectDictionary<Path, Tab> openedEditors;

    /**
     * The flag for ignoring changing the list of opened editors.
     */
    private boolean ignoreOpenedFiles;
    private final Set<Path> opening = new HashSet<>();
    private int workspaceGeneration;

    /**
     * Instantiates a new Editor area component.
     */
    public EditorAreaComponent() {
        setId(CSSIds.EDITOR_AREA_COMPONENT);
        setPickOnBounds(true);

        this.openedEditors = DictionaryFactory.newConcurrentAtomicObjectDictionary();

        final ObservableList<Tab> tabs = getTabs();
        tabs.addListener(this::processChangeTabs);

        final SingleSelectionModel<Tab> selectionModel = getSelectionModel();
        selectionModel.selectedItemProperty().addListener((observable, oldValue, newValue) -> {

            Path newCurrentFile = null;

            if (newValue != null) {

                final ObservableMap<Object, Object> properties = newValue.getProperties();
                final FileEditor fileEditor = (FileEditor) properties.get(KEY_EDITOR);
                fileEditor.onShown();

                newCurrentFile = fileEditor.getEditFile();
            }

            if (oldValue != null) {
                final ObservableMap<Object, Object> properties = oldValue.getProperties();
                final FileEditor fileEditor = (FileEditor) properties.get(KEY_EDITOR);
                fileEditor.onDismissed();
            }

            final Workspace workspace = Objects.requireNonNull(WORKSPACE_MANAGER.getCurrentWorkspace(),
                    "The current workspace can't be null.");

            workspace.updateCurrentEditedFile(newCurrentFile);

            processShowEditor(oldValue, newValue);
        });

        FX_EVENT_MANAGER.addEventHandler(RequestedOpenFileEvent.EVENT_TYPE, event -> processOpenFile((RequestedOpenFileEvent) event));
        FX_EVENT_MANAGER.addEventHandler(RequestedCreateFileEvent.EVENT_TYPE, event -> processCreateFile((RequestedCreateFileEvent) event));
        FX_EVENT_MANAGER.addEventHandler(RequestedConvertFileEvent.EVENT_TYPE, event -> processConvertFile((RequestedConvertFileEvent) event));
        FX_EVENT_MANAGER.addEventHandler(RenamedFileEvent.EVENT_TYPE, event -> processEvent((RenamedFileEvent) event));
        FX_EVENT_MANAGER.addEventHandler(MovedFileEvent.EVENT_TYPE, event -> processEvent((MovedFileEvent) event));
        FX_EVENT_MANAGER.addEventHandler(ChangedCurrentAssetFolderEvent.EVENT_TYPE, event -> processEvent((ChangedCurrentAssetFolderEvent) event));
    }

    /**
     * Handle changing the current asset folder.
     */
    private void processEvent(@NotNull final ChangedCurrentAssetFolderEvent event) {
        workspaceGeneration++;
        opening.clear();
        setIgnoreOpenedFiles(true);
        try {

            final ObservableList<Tab> tabs = getTabs();
            tabs.clear();

            loadOpenedFiles();

        } finally {
            setIgnoreOpenedFiles(false);
        }
    }

    /**
     * @param ignoreOpenedFiles the flag for ignoring changing the list of opened editors.
     */
    private void setIgnoreOpenedFiles(final boolean ignoreOpenedFiles) {
        this.ignoreOpenedFiles = ignoreOpenedFiles;
    }

    /**
     * @return the flag for ignoring changing the list of opened editors.
     */
    private boolean isIgnoreOpenedFiles() {
        return ignoreOpenedFiles;
    }

    /**
     * Handle renaming a file.
     */
    private void processEvent(@NotNull final RenamedFileEvent event) {

        final Path prevFile = event.getPrevFile();
        final Path newFile = event.getNewFile();

        final ConcurrentObjectDictionary<Path, Tab> openedEditors = getOpenedEditors();
        final Tab tab = DictionaryUtils.getInReadLock(openedEditors, prevFile, ObjectDictionary::get);
        if (tab == null) return;

        final ObservableMap<Object, Object> properties = tab.getProperties();
        final FileEditor fileEditor = (FileEditor) properties.get(KEY_EDITOR);
        fileEditor.onRenamed(prevFile, newFile);

        final Path editFile = fileEditor.getEditFile();
        if (!editFile.equals(newFile)) return;

        if (fileEditor.isDirty()) {
            tab.setText("*" + fileEditor.getFileName());
        } else {
            tab.setText(fileEditor.getFileName());
        }

        final Workspace workspace = WORKSPACE_MANAGER.getCurrentWorkspace();

        if (workspace != null) {
            workspace.removeOpenedFile(prevFile);
            workspace.addOpenedFile(newFile, fileEditor);
        }

        DictionaryUtils.runInWriteLock(openedEditors, prevFile, ObjectDictionary::remove);
        DictionaryUtils.runInWriteLock(openedEditors, newFile, tab, ObjectDictionary::put);
    }

    /**
     * Handle moving a file.
     */
    private void processEvent(@NotNull final MovedFileEvent event) {

        final Path prevFile = event.getPrevFile();
        final Path newFile = event.getNewFile();

        final ObservableList<Tab> tabs = getTabs();
        tabs.forEach(tab -> {

            final ObservableMap<Object, Object> properties = tab.getProperties();
            final FileEditor fileEditor = (FileEditor) properties.get(KEY_EDITOR);
            fileEditor.onMoved(prevFile, newFile);

            final Path editFile = fileEditor.getEditFile();
            if (!editFile.equals(newFile)) return;

            final Workspace workspace = WORKSPACE_MANAGER.getCurrentWorkspace();

            if (workspace != null) {
                workspace.removeOpenedFile(prevFile);
                workspace.addOpenedFile(newFile, fileEditor);
            }
        });
    }

    /**
     * Handle the request for converting a file.
     */
    private void processConvertFile(@NotNull final RequestedConvertFileEvent event) {

        final Path file = event.getFile();
        final FileConverterDescription description = event.getDescription();

        final FileConverter converter = FILE_CONVERTER_REGISTRY.newCreator(description, file);
        if (converter == null) return;

        converter.convert(file);
    }

    /**
     * @return the tale of opened editors.
     */
    @NotNull
    private ConcurrentObjectDictionary<Path, Tab> getOpenedEditors() {
        return openedEditors;
    }

    /**
     * Handle the request for creating a file.
     */
    private void processCreateFile(@NotNull final RequestedCreateFileEvent event) {

        final Path file = event.getFile();
        final FileCreatorDescription description = event.getDescription();

        final FileCreator fileCreator = CREATOR_REGISTRY.newCreator(description, file);
        if (fileCreator == null) return;

        fileCreator.start(file);
    }

    /**
     * Handle the request for closing an Editor.
     */
    private void processChangeTabs(@NotNull final ListChangeListener.Change<? extends Tab> change) {
        if (!change.next()) return;

        final List<? extends Tab> removed = change.getRemoved();
        if (removed == null || removed.isEmpty()) return;

        removed.forEach(tab -> {

            final ObservableMap<Object, Object> properties = tab.getProperties();
            final FileEditor fileEditor = (FileEditor) properties.get(KEY_EDITOR);
            final Path editFile = fileEditor.getEditFile();

            DictionaryUtils.runInWriteLock(getOpenedEditors(), editFile, ObjectDictionary::remove);

            fileEditor.onClosed();

            if (isIgnoreOpenedFiles()) return;

            final Workspace workspace = WORKSPACE_MANAGER.getCurrentWorkspace();
            if (workspace != null) workspace.removeOpenedFile(editFile);
        });
    }

    /**
     * Get the current showed editor.
     *
     * @return the current editor.
     */
    @Nullable
    public FileEditor getCurrentEditor() {
        final Tab selectedTab = getSelectionModel().getSelectedItem();
        if (selectedTab == null) return null;
        final ObservableMap<Object, Object> properties = selectedTab.getProperties();
        return (FileEditor) properties.get(KEY_EDITOR);
    }

    /**
     * Handle changing an active editor.
     *
     * @param prevTab the previous editor.
     * @param newTab  the new editor.
     */
    private void processShowEditor(@Nullable final Tab prevTab, @Nullable final Tab newTab) {

        var previous = statesOf(prevTab);
        var next = statesOf(newTab);
        var viewport = JFX_APPLICATION.getSceneProcessor();
        boolean enabled = next.length != 0;
        JFX_APPLICATION.getScene().getViewportImage().setVisible(enabled);
        EXECUTOR_MANAGER.addEditorThreadTask(() -> {
            var manager = EDITOR.getStateManager();
            for (var state : previous) manager.detach(state);
            for (var state : next) manager.attach(state);
            viewport.setEnabled(enabled);
        });
    }

    private static EditorAppState[] statesOf(Tab tab) {
        if (tab == null) return new EditorAppState[0];
        var editor = (FileEditor) tab.getProperties().get(KEY_EDITOR);
        return editor.getStates().toArray(EditorAppState.class);
    }

    /**
     * Handle the request for opening a file.
     */
    private void processOpenFile(@NotNull final RequestedOpenFileEvent event) {

        final Path file = event.getFile();

        final ConcurrentObjectDictionary<Path, Tab> openedEditors = getOpenedEditors();
        final Tab tab = DictionaryUtils.getInReadLock(openedEditors, file, ObjectDictionary::get);

        if (tab != null) {
            final SingleSelectionModel<Tab> selectionModel = getSelectionModel();
            selectionModel.select(tab);
            return;
        }

        if (!opening.add(file)) return;
        final var scene = JFX_APPLICATION.getScene();
        final int generation = workspaceGeneration;
        final var description = event.getDescription();
        final boolean show = event.isNeedShow();
        scene.incrementLoading();
        // JavaFX controls must be constructed and populated on the application thread.
        EXECUTOR_MANAGER.addFXTask(() -> {
            if (generation != workspaceGeneration) {
                scene.decrementLoading();
                return;
            }
            final FileEditor editor;
            try {
                editor = description == null ? EDITOR_REGISTRY.createEditorFor(file)
                        : EDITOR_REGISTRY.createEditorFor(description, file);
            } catch (Exception | LinkageError e) {
                opening.remove(file);
                scene.decrementLoading();
                EditorUtil.handleException(LOGGER, this, new Exception(e));
                return;
            }
            if (editor == null) {
                opening.remove(file);
                scene.decrementLoading();
                return;
            }
            EXECUTOR_MANAGER.supplyAsync(() -> editor.prepareOpen(file))
                    .whenCompleteAsync((apply, error) -> {
                        try {
                            if (generation != workspaceGeneration) return;
                            if (error != null) throw new Exception("Cannot open " + file, error);
                            apply.run();
                            addEditor(editor, show);
                        } catch (Exception | LinkageError e) {
                            editor.onClosed();
                            EditorUtil.handleException(LOGGER, this, new Exception(e));
                        } finally {
                            if (generation == workspaceGeneration) opening.remove(file);
                            scene.decrementLoading();
                        }
                    }, Platform::runLater);
        });
    }

    /**
     * Add and open new editor.
     *
     * @param editor   the editor
     * @param needShow the need show
     */
    public void addEditor(@NotNull final FileEditor editor, final boolean needShow) {

        final Path editFile = editor.getEditFile();

        final Tab tab = new Tab(editor.getFileName());
        tab.setGraphic(new ImageView(ICON_MANAGER.getIcon(editFile, DEFAULT_FILE_ICON_SIZE)));
        tab.setContent(editor.getPage());

        final ObservableMap<Object, Object> properties = tab.getProperties();
        properties.put(KEY_EDITOR, editor);

        editor.dirtyProperty().addListener((observable, oldValue, newValue) -> {
            tab.setText(newValue == Boolean.TRUE ? "*" + editor.getFileName() : editor.getFileName());
        });

        final ObservableList<Tab> tabs = getTabs();
        tabs.add(tab);

        if (needShow) {
            final SingleSelectionModel<Tab> selectionModel = getSelectionModel();
            selectionModel.select(tab);
        }

        DictionaryUtils.runInWriteLock(getOpenedEditors(), editFile, tab, ObjectDictionary::put);

        if (isIgnoreOpenedFiles()) {
            return;
        }

        final Workspace workspace = WORKSPACE_MANAGER.getCurrentWorkspace();

        if (workspace != null) {
            workspace.addOpenedFile(editFile, editor);
        }
    }

    @Override
    public String getComponentId() {
        return COMPONENT_ID;
    }

    @Override
    public void notifyFinishBuild() {
        setIgnoreOpenedFiles(true);
        try {
            loadOpenedFiles();
        } finally {
            setIgnoreOpenedFiles(false);
        }
    }

    private void loadOpenedFiles() {

        final Workspace workspace = WORKSPACE_MANAGER.getCurrentWorkspace();
        if (workspace == null) return;

        final Path assetFolder = workspace.getAssetFolder();
        final String editFile = workspace.getCurrentEditedFile();

        final Map<String, String> openedFiles = workspace.getOpenedFiles();
        openedFiles.forEach((assetPath, editorId) -> {

            final EditorDescription description = EDITOR_REGISTRY.getDescription(editorId);
            if (description == null) return;

            final Path file = assetFolder.resolve(assetPath);
            if (!Files.exists(file)) return;

            final RequestedOpenFileEvent event = new RequestedOpenFileEvent();
            event.setFile(file);
            event.setDescription(description);
            event.setNeedShow(StringUtils.equals(assetPath, editFile));

            processOpenFile(event);
        });
    }
}
