package com.ss.editor.ui.component.editor.impl.scene;

import com.jme3.asset.AssetManager;
import com.jme3.asset.MaterialKey;
import com.jme3.asset.ModelKey;
import com.jme3.audio.AudioNode;
import com.jme3.light.DirectionalLight;
import com.jme3.light.Light;
import com.jme3.light.PointLight;
import com.jme3.light.SpotLight;
import com.jme3.material.Material;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.Control;
import com.jme3.texture.Texture;
import com.ss.editor.FileExtensions;
import com.ss.editor.Messages;
import com.ss.editor.annotation.FXThread;
import com.ss.editor.annotation.FromAnyThread;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.control.transform.SceneEditorControl.TransformType;
import com.ss.editor.control.transform.SnapSettings;
import com.ss.editor.control.transform.TransformBatch;
import com.ss.editor.control.transform.TransformOperation;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.manager.WorkspaceManager;
import com.ss.editor.model.CameraPose;
import com.ss.editor.model.editor.ModelEditingProvider;
import com.ss.editor.model.scene.HierarchyEdit;
import com.ss.editor.model.scene.Prefabs;
import com.ss.editor.model.scene.Primitive;
import com.ss.editor.model.scene.SceneSelection;
import com.ss.editor.model.scene.ViewportVisibility;
import com.ss.editor.model.undo.EditorOperation;
import com.ss.editor.model.undo.UndoRedoOperationControl;
import com.ss.editor.model.undo.UndoableEditor;
import com.ss.editor.model.undo.editor.ModelChangeConsumer;
import com.ss.editor.model.workspace.Workspace;
import com.ss.editor.play.SceneSnapshot;
import com.ss.editor.scene.EditorAudioNode;
import com.ss.editor.scene.EditorLightNode;
import com.ss.editor.state.editor.impl.StatsAppState;
import com.ss.editor.state.editor.impl.scene.AbstractSceneEditorAppState;
import com.ss.editor.ui.Icons;
import com.ss.editor.ui.component.editing.EditingComponentContainer;
import com.ss.editor.ui.component.editing.terrain.TerrainEditingComponent;
import com.ss.editor.ui.component.editor.ViewportPane;
import com.ss.editor.ui.component.editor.impl.AbstractFileEditor;
import com.ss.editor.ui.component.editor.scripting.EditorScriptingComponent;
import com.ss.editor.ui.component.editor.state.impl.AbstractModelFileEditorState;
import com.ss.editor.ui.component.split.pane.EditorToolSplitPane;
import com.ss.editor.ui.component.tab.EditorToolComponent;
import com.ss.editor.ui.controller.model.property.ModelPropertyEditor;
import com.ss.editor.ui.controller.model.property.operation.ModelPropertyOperation;
import com.ss.editor.ui.controller.model.tree.ModelNodeTree;
import com.ss.editor.ui.controller.model.tree.action.operation.AddChildOperation;
import com.ss.editor.ui.controller.model.tree.action.operation.RemoveChildOperation;
import com.ss.editor.ui.controller.model.tree.action.operation.RemoveControlOperation;
import com.ss.editor.ui.controller.model.tree.action.operation.RemoveLightOperation;
import com.ss.editor.ui.controller.tree.node.ModelNode;
import com.ss.editor.ui.css.CSSClasses;
import com.ss.editor.ui.event.impl.FileChangedEvent;
import com.ss.editor.ui.navigation.SearchPalette;
import com.ss.editor.ui.util.DynamicIconSupport;
import com.ss.editor.ui.util.UIUtils;
import com.ss.editor.util.LayerVisibility;
import com.ss.editor.util.MaterialUtils;
import com.ss.editor.util.NodeUtils;
import com.ss.rlib.ui.util.FXUtils;
import com.ss.rlib.util.FileUtils;
import com.ss.rlib.util.array.Array;
import com.ss.rlib.util.array.ArrayFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import tonegod.emitter.filter.TonegodTranslucentBucketFilter;

import static com.ss.editor.control.transform.SceneEditorControl.LOADED_MODEL_KEY;
import static com.ss.editor.util.EditorUtil.*;
import static com.ss.editor.util.MaterialUtils.saveIfNeedTextures;
import static com.ss.editor.util.MaterialUtils.updateMaterialIdNeed;
import static com.ss.rlib.util.ClassUtils.unsafeCast;
import static com.ss.rlib.util.ObjectUtils.notNull;

/**
 * The base implementation of a model file editor.
 *
 * @param <IM> the type of {@link AbstractSceneFileEditor}
 * @param <M>  the type edited object.
 * @param <MA> the type of {@link AbstractSceneEditorAppState}
 * @param <ES> the type of an editor state.
 * @author JavaSaBr
 */
public abstract class AbstractSceneFileEditor<IM extends AbstractSceneFileEditor, M extends Spatial,
        MA extends AbstractSceneEditorAppState<IM, M>, ES extends AbstractModelFileEditorState>
        extends AbstractFileEditor<StackPane> implements UndoableEditor, ModelChangeConsumer, ModelEditingProvider {

    private static final int OBJECTS_TOOL = 0;
    private static final int EDITING_TOOL = 1;

    private static final Array<String> ACCEPTED_FILES = ArrayFactory.newArray(String.class);

    static {
        ACCEPTED_FILES.add(FileExtensions.JME_MATERIAL);
        ACCEPTED_FILES.add(FileExtensions.JME_OBJECT);
    }

    /**
     * The 3D part of this editor.
     */
    @NotNull
    private final MA editorAppState;

    /**
     * The stats app state.
     */
    @NotNull
    private final StatsAppState statsAppState;

    /**
     * The operation controller.
     */
    @NotNull
    private final UndoRedoOperationControl operationControl;

    /**
     * The opened model.
     */
    @Nullable
    private M currentModel;

    /**
     * The model tree.
     */
    @Nullable
    private ModelNodeTree modelNodeTree;

    /**
     * The model property editor.
     */
    @Nullable
    private ModelPropertyEditor modelPropertyEditor;

    /**
     * The container of editing components.
     */
    @Nullable
    private EditingComponentContainer editingComponentContainer;

    /**
     * The scripting component.
     */
    @Nullable
    private EditorScriptingComponent scriptingComponent;

    /**
     * The container of property editor in objects tool.
     */
    @Nullable
    private VBox propertyEditorObjectsContainer;
    private MultiTransformInspector multiInspector;

    /**
     * The container of model node tree in objects tool.
     */
    @Nullable
    private VBox modelNodeTreeObjectsContainer;

    /**
     * The container of model node tree in editing tool.
     */
    @Nullable
    private VBox modelNodeTreeEditingContainer;

    /**
     * The stats container.
     */
    @Nullable
    private VBox statsContainer;

    /**
     * The state of this editor.
     */
    @Nullable
    protected ES editorState;

    /**
     * The main split container.
     */
    @Nullable
    private EditorToolSplitPane mainSplitContainer;

    /**
     * The editor tool component.
     */
    @Nullable
    private EditorToolComponent editorToolComponent;

    /**
     * The pane of editor area.
     */
    @Nullable
    private ViewportPane editorAreaPane;

    /**
     * The selection toggle.
     */
    @Nullable
    private ToggleButton selectionButton;

    /**
     * The grid toggle.
     */
    @Nullable
    private ToggleButton gridButton;

    /**
     * The statistics toggle.
     */
    @Nullable
    private ToggleButton statisticsButton;

    private EnumMap<TransformType, ToggleButton> tools;

    /**
     * The flag of ignoring listeners.
     */
    private boolean ignoreListeners;

    /**
     * The flag of ignoring camera moving.
     */
    private boolean ignoreCameraMove;

    /**
     * Instantiates a new Abstract scene file editor.
     */
    public AbstractSceneFileEditor() {
        this.editorAppState = createEditorAppState();
        this.operationControl = new UndoRedoOperationControl(this);
        this.statsAppState = new StatsAppState(notNull(statsContainer));
        addEditorState(editorAppState);
        addEditorState(statsAppState);
        statsAppState.show(true);
        configureObjectPanels();
        processChangeTool(-1, OBJECTS_TOOL);
    }

    private void configureObjectPanels() {
        var find = panelButton("Find", "Find by name, parent or type (Ctrl+Shift+F)", this::findObject);
        var frame = panelButton("Frame", "Frame selection (F)", () -> frame(true));
        var isolate = panelButton("Isolate", "Show only the selection (Shift+H)", this::isolateSelection);
        var empty = selectedObjects.map(List::isEmpty);
        frame.disableProperty().bind(empty);
        isolate.disableProperty().bind(empty);
        modelNodeTreeObjectsContainer.getChildren().add(panelHeader("Hierarchy", find, frame, isolate));
        var count = new Label();
        count.textProperty().bind(selectedObjects.map(items ->
                items.size() > 1 ? items.size() + " selected" : ""));
        count.getStyleClass().add("inspector-hint");
        propertyEditorObjectsContainer.getChildren().addFirst(panelHeader("Inspector", count));
    }

    private static HBox panelHeader(String title, javafx.scene.Node... actions) {
        var label = new Label(title);
        label.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(label, Priority.ALWAYS);
        label.getStyleClass().add("inspector-title");
        var header = new HBox(3, label);
        header.getChildren().addAll(actions);
        header.getStyleClass().add("scene-panel-header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private static Button panelButton(String label, String tooltip, Runnable action) {
        var button = new Button(label);
        button.setTooltip(new Tooltip(tooltip));
        button.setOnAction(event -> action.run());
        return button;
    }

    /**
     * Create editor app state ma.
     *
     * @return the ma
     */
    @NotNull
    protected abstract MA createEditorAppState();

    @NotNull
    @Override
    protected StackPane createRoot() {
        return new StackPane();
    }

    /**
     * Gets editor app state.
     *
     * @return the 3D part of this editor.
     */
    @NotNull
    protected MA getEditorAppState() {
        return editorAppState;
    }

    /**
     * Gets editor state.
     *
     * @return the state of this editor.
     */
    @Nullable
    protected ES getEditorState() {
        return editorState;
    }

    /**
     * Gets model node tree.
     *
     * @return the model tree.
     */
    @NotNull
    protected ModelNodeTree getModelNodeTree() {
        return notNull(modelNodeTree);
    }

    /**
     * Gets model property editor.
     *
     * @return the model property editor.
     */
    @NotNull
    protected ModelPropertyEditor getModelPropertyEditor() {
        return notNull(modelPropertyEditor);
    }

    /**
     * @return the container of editing components.
     */
    @NotNull
    private EditingComponentContainer getEditingComponentContainer() {
        return notNull(editingComponentContainer);
    }

    /**
     * @return the container of property editor in objects tool.
     */
    @NotNull
    private VBox getPropertyEditorObjectsContainer() {
        return notNull(propertyEditorObjectsContainer);
    }

    /**
     * @return the container of model node tree in editing tool.
     */
    @NotNull
    private VBox getModelNodeTreeEditingContainer() {
        return notNull(modelNodeTreeEditingContainer);
    }

    /**
     * @return the container of model node tree in objects tool.
     */
    @NotNull
    private VBox getModelNodeTreeObjectsContainer() {
        return notNull(modelNodeTreeObjectsContainer);
    }

    @Override
    protected void processChangedFile(@NotNull final FileChangedEvent event) {
        super.processChangedFile(event);

        final Path file = event.getFile();
        final String extension = FileUtils.getExtension(file);

        if (extension.endsWith(FileExtensions.JME_MATERIAL)) {
            EXECUTOR_MANAGER.addEditorThreadTask(() -> updateMaterial(file));
        } else if (MaterialUtils.isShaderFile(file) || MaterialUtils.isTextureFile(file)) {
            EXECUTOR_MANAGER.addEditorThreadTask(() -> updateMaterials(file));
        }
    }

    /**
     * Updating a material from the file.
     */
    private void updateMaterial(@NotNull final Path file) {

        final Path assetFile = notNull(getAssetFile(file), "Not found asset file for " + file);
        final String assetPath = toAssetPath(assetFile);

        final M currentModel = getCurrentModel();

        final Array<Geometry> geometries = ArrayFactory.newArray(Geometry.class);
        NodeUtils.addGeometryWithMaterial(currentModel, geometries, assetPath);
        if (geometries.isEmpty()) return;

        final AssetManager assetManager = EDITOR.getAssetManager();
        final Material material = assetManager.loadMaterial(assetPath);
        geometries.forEach(geometry -> geometry.setMaterial(material));

        final TonegodTranslucentBucketFilter translucentBucketFilter = EDITOR.getTranslucentBucketFilter();
        translucentBucketFilter.refresh();
    }

    /**
     * Updating materials.
     */
    private void updateMaterials(@NotNull final Path file) {

        final M currentModel = getCurrentModel();
        final AtomicInteger needRefresh = new AtomicInteger();

        NodeUtils.visitGeometry(currentModel, geometry -> {

            final Material material = geometry.getMaterial();
            final Material newMaterial = updateMaterialIdNeed(file, material);

            if (newMaterial != null) {
                geometry.setMaterial(newMaterial);
                needRefresh.incrementAndGet();
            }
        });

        if (needRefresh.get() < 1) {
            return;
        }

        final TonegodTranslucentBucketFilter translucentBucketFilter = EDITOR.getTranslucentBucketFilter();
        translucentBucketFilter.refresh();
    }

    /**
     * Handle a added model.
     *
     * @param model the model
     */
    protected void handleAddedObject(@NotNull final Spatial model) {

        final MA editorState = getEditorAppState();
        final Array<Light> lights = ArrayFactory.newArray(Light.class);
        final Array<AudioNode> audioNodes = ArrayFactory.newArray(AudioNode.class);

        NodeUtils.addLight(model, lights);
        NodeUtils.addAudioNodes(model, audioNodes);

        lights.forEach(editorState, (light, state) -> state.addLight(light));
        audioNodes.forEach(editorState, (audioNode, state) -> state.addAudioNode(audioNode));
    }

    /**
     * Handle a removed model.
     *
     * @param model the model
     */
    protected void handleRemovedObject(@NotNull final Spatial model) {

        final MA editorState = getEditorAppState();
        final Array<Light> lights = ArrayFactory.newArray(Light.class);
        final Array<AudioNode> audioNodes = ArrayFactory.newArray(AudioNode.class);

        NodeUtils.addLight(model, lights);
        NodeUtils.addAudioNodes(model, audioNodes);

        lights.forEach(editorState, (light, state) -> state.removeLight(light));
        audioNodes.forEach(editorState, (audioNode, state) -> state.removeAudioNode(audioNode));
    }

    /**
     * Load the saved state.
     */
    protected void loadState() {

        final EditorScriptingComponent scriptingComponent = notNull(this.scriptingComponent);
        scriptingComponent.addVariable("root", getCurrentModel());
        scriptingComponent.addVariable("assetManager", EDITOR.getAssetManager());
        scriptingComponent.addImport(Spatial.class);
        scriptingComponent.addImport(Geometry.class);
        scriptingComponent.addImport(Control.class);
        scriptingComponent.addImport(Node.class);
        scriptingComponent.addImport(Light.class);
        scriptingComponent.addImport(DirectionalLight.class);
        scriptingComponent.addImport(PointLight.class);
        scriptingComponent.addImport(SpotLight.class);
        scriptingComponent.addImport(Material.class);
        scriptingComponent.addImport(Texture.class);
        scriptingComponent.setExampleCode("root.attachChild(\nnew Node(\"created from Groovy\"));");
        scriptingComponent.buildHeader();

        final WorkspaceManager workspaceManager = WorkspaceManager.getInstance();
        final Workspace currentWorkspace = notNull(workspaceManager.getCurrentWorkspace(),
                "Current workspace can't be null.");

        final ES editorState = currentWorkspace.getEditorState(getEditFile(), defaultState());
        this.editorState = editorState;
        notNull(mainSplitContainer).updateFor(editorState);
        setSnapping(editorState.snapping());
        setLocalAxes(editorState.localAxes());
        notNull(gridButton).setSelected(editorState.isEnableGrid());
        notNull(statisticsButton).setSelected(editorState.isShowStatistics());
        notNull(selectionButton).setSelected(editorState.isEnableSelection());

        final TransformType transformType = TransformType.valueOf(editorState.getTransformationType());

        tools.get(transformType).setSelected(true);

        final MA editorAppState = getEditorAppState();
        final Vector3f cameraLocation = editorState.getCameraLocation();

        final float hRotation = editorState.getCameraHRotation();
        final float vRotation = editorState.getCameraVRotation();
        final float tDistance = editorState.getCameraTDistance();

        EXECUTOR_MANAGER.addEditorThreadTask(() -> editorAppState.updateCamera(cameraLocation, hRotation, vRotation, tDistance));
    }

    public void frame(boolean selectionOnly) {
        EXECUTOR_MANAGER.addEditorThreadTask(() -> editorAppState.frame(selectionOnly));
    }

    public CompletableFuture<Void> saveBookmark(int slot) {
        var state = getEditorState();
        if (state == null) return CompletableFuture.completedFuture(null);
        return CompletableFuture.runAsync(() -> state.bookmark(slot, editorAppState.capturePose()),
                EXECUTOR_MANAGER::addEditorThreadTask);
    }

    public boolean hasBookmark(int slot) {
        var state = getEditorState();
        return state != null && state.bookmark(slot) != null;
    }

    public void restoreBookmark(int slot) {
        var state = getEditorState();
        if (state == null) return;
        CameraPose pose = state.bookmark(slot);
        if (pose == null) return;
        EXECUTOR_MANAGER.addEditorThreadTask(() -> {
            editorAppState.updateCamera(pose.center(), pose.horizontal(), pose.vertical(), pose.distance());
            notifyChangedCamera(pose.center(), pose.horizontal(), pose.vertical(), pose.distance());
        });
    }

    public void findObject() {
        var objects = sceneObjects();
        new SearchPalette(getPage().getScene().getWindow(), "Find scene object", "Search by name, parent or type…",
                query -> objects.thenCompose(items -> EXECUTOR_MANAGER.supplyAsync(() ->
                        items.stream().filter(SearchPalette.Result.matching(query)).limit(60).toList()))).show();
    }

    /** Snapshot names on the render thread. Searching the result never reads the live model. */
    private CompletableFuture<List<SearchPalette.Result>> sceneObjects() {
        var result = new CompletableFuture<List<SearchPalette.Result>>();
        EXECUTOR_MANAGER.addEditorThreadTask(() -> {
            try {
                var objects = new java.util.ArrayList<SearchPalette.Result>();
                var root = getCurrentModel();
                root.breadthFirstTraversal(spatial -> {
                    for (var n = spatial.getParent(); n != null && n != root; n = n.getParent()) {
                        if (n instanceof AssetLinkNode) return;
                    }
                    String name = java.util.Objects.toString(spatial.getName(), "(unnamed)");
                    var parent = spatial.getParent();
                    String detail = spatial == root || parent == null ? "Root" :
                            java.util.Objects.toString(parent.getName(), "(unnamed)") + " / " + spatial.getClass().getSimpleName();
                    objects.add(new SearchPalette.Result(name, detail, () -> {
                        if (getCurrentModel() == root) notifySelected(spatial);
                    }));
                });
                result.complete(objects);
            } catch (RuntimeException error) {
                result.completeExceptionally(error);
            }
        });
        return result;
    }

    @Override
    public void notifyChangedCamera(@NotNull final Vector3f cameraLocation, final float hRotation,
                                    final float vRotation, final float targetDistance) {

        final ES editorState = getEditorState();
        if (editorState == null) return;

        editorState.setCameraHRotation(hRotation);
        editorState.setCameraVRotation(vRotation);
        editorState.setCameraTDistance(targetDistance);
        editorState.setCameraLocation(cameraLocation);
    }

    @Override
    protected void processKeyReleased(@NotNull final KeyEvent event) {
        if (event.getTarget() instanceof TextInputControl || event.isMetaDown()) return;
        if (event.getCode() == KeyCode.H && !event.isControlDown()) {
            if (event.isAltDown()) showAll();
            else if (event.isShiftDown()) isolateSelection();
            else hideSelection();
            event.consume();
            return;
        }
        if (event.isAltDown()) return;
        // The engine already handles Ctrl+Z/Y while the viewport owns focus.
        if (event.isControlDown() && event.getTarget() == JFX_APPLICATION.getScene().getViewportImage()) return;
        if (handleKeyActionImpl(event.getCode(), false, event.isControlDown(), isButtonMiddleDown())) {
            event.consume();
        }
    }

    @Override
    protected boolean handleKeyActionImpl(@NotNull final KeyCode keyCode, final boolean isPressed,
                                          final boolean isControlDown, final boolean isButtonMiddleDown) {
        if (isPressed) return false;

        if (isControlDown && keyCode == KeyCode.Z) {
            undo();
            return true;
        } else if (isControlDown && keyCode == KeyCode.Y) {
            redo();
            return true;
        }
        if (isControlDown || isButtonMiddleDown) return false;
        TransformType tool = switch (keyCode) {
            case Q -> TransformType.NONE;
            case W, G -> TransformType.MOVE_TOOL;
            case E -> TransformType.ROTATE_TOOL;
            case R, S -> TransformType.SCALE_TOOL;
            default -> null;
        };
        if (tool != null) {
            tools.get(tool).setSelected(true);
            return true;
        }
        if (keyCode == KeyCode.END && !selectedObjects().isEmpty()) {
            dropToFloor();
            return true;
        }
        if (keyCode == KeyCode.F) {
            frame(true);
            return true;
        } else if (keyCode == KeyCode.DELETE) {
            if (getModelNodeTree().getTreeView().getSelectionModel().getSelectedItems().size() > 1) {
                deleteSelection();
                return true;
            }

            final ModelNodeTree modelNodeTree = getModelNodeTree();
            final ModelNode<?> selected = modelNodeTree.getSelected();
            if (selected == null || !selected.canRemove()) return false;

            final Object element = selected.getElement();
            final ModelNode<?> parent = selected.getParent();
            final Object parentElement = parent == null ? null : parent.getElement();

            if (element instanceof Spatial) {
                final Spatial spatial = (Spatial) element;
                execute(new RemoveChildOperation(spatial, spatial.getParent()));
            } else if (element instanceof Light && parentElement instanceof Node) {
                final Light light = (Light) element;
                execute(new RemoveLightOperation(light, (Node) parentElement));
            } else if (element instanceof Control && parentElement instanceof Spatial) {
                final Control control = (Control) element;
                execute(new RemoveControlOperation(control, (Spatial) parentElement));
            }

            return true;
        }

        return super.handleKeyActionImpl(keyCode, false, isControlDown, isButtonMiddleDown);
    }

    /**
     * Redo the last operation.
     */
    @FromAnyThread
    public void redo() {
        final UndoRedoOperationControl operationControl = getOperationControl();
        operationControl.redo();
    }

    /**
     * Undo the last operation.
     */
    @FromAnyThread
    public void undo() {
        final UndoRedoOperationControl operationControl = getOperationControl();
        operationControl.undo();
    }

    /**
     * Is ignore listeners boolean.
     *
     * @return true if needs to ignore events.
     */
    protected boolean isIgnoreListeners() {
        return ignoreListeners;
    }

    /**
     * Sets ignore listeners.
     *
     * @param ignoreListeners true if needs to ignore events.
     */
    protected void setIgnoreListeners(final boolean ignoreListeners) {
        this.ignoreListeners = ignoreListeners;
    }

    /**
     * @return true if need to ignore moving camera.
     */
    private boolean isIgnoreCameraMove() {
        return ignoreCameraMove;
    }

    /**
     * @param ignoreCameraMove true if need to ignore moving camera.
     */
    private void setIgnoreCameraMove(final boolean ignoreCameraMove) {
        this.ignoreCameraMove = ignoreCameraMove;
    }

    /**
     * Sets current model.
     *
     * @param currentModel the opened model.
     */
    protected void setCurrentModel(@NotNull final M currentModel) {
        this.currentModel = currentModel;
        addObjectsButton.setDisable(!canAddObjects());
    }

    @NotNull
    @Override
    public M getCurrentModel() {
        return notNull(currentModel);
    }

    @Override
    public void notifyChangeProperty(@Nullable final Object parent, @NotNull final Object object,
                                     @NotNull final String propertyName) {

        final ModelPropertyEditor modelPropertyEditor = getModelPropertyEditor();
        modelPropertyEditor.syncFor(object);

        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.notifyChanged(parent, object);

        final EditingComponentContainer editingComponentContainer = getEditingComponentContainer();
        editingComponentContainer.notifyChangeProperty(object, propertyName);
    }

    @Override
    public void notifyChangePropertyCount(@Nullable final Object parent, @NotNull final Object object) {
        final ModelPropertyEditor modelPropertyEditor = getModelPropertyEditor();
        modelPropertyEditor.rebuildFor(object, parent);
    }

    @Override
    public void notifyAddedChild(@NotNull final Object parent, @NotNull final Object added, final int index) {

        final MA editorAppState = getEditorAppState();
        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.notifyAdded(parent, added, index);

        if (added instanceof Light) {
            editorAppState.addLight((Light) added);
        } else if (added instanceof AudioNode) {
            editorAppState.addAudioNode((AudioNode) added);
        } else if (added instanceof Spatial) {
            handleAddedObject((Spatial) added);
        }
    }

    @Override
    public void notifyRemovedChild(@NotNull final Object parent, @NotNull final Object removed) {

        final MA editorAppState = getEditorAppState();
        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.notifyRemoved(parent, removed);

        if (removed instanceof Light) {
            editorAppState.removeLight((Light) removed);
        } else if (removed instanceof AudioNode) {
            editorAppState.removeAudioNode((AudioNode) removed);
        } else if (removed instanceof Spatial) {
            handleRemovedObject((Spatial) removed);
        }
    }

    @Override
    public void notifyReplaced(@NotNull final Node parent, @NotNull final Spatial oldChild, @NotNull final Spatial newChild) {

        final MA editorAppState = getEditorAppState();
        final Spatial currentModel = getCurrentModel();

        if (currentModel == oldChild) {
            final M replacement = notNull(unsafeCast(newChild));
            setCurrentModel(replacement);
            editorAppState.openModel(replacement);
        }

        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.notifyReplace(parent, oldChild, newChild);
    }

    @Override
    public void notifyReplaced(@NotNull final Object parent, @Nullable final Object oldChild, @Nullable final Object newChild) {
        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.notifyReplace(parent, oldChild, newChild);
    }

    @Override
    public void notifyMoved(@NotNull final Node prevParent, @NotNull final Node newParent, @NotNull final Spatial child, int index) {
        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.notifyMoved(prevParent, newParent, child, index);
    }

    @Override
    public void execute(@NotNull final EditorOperation operation) {
        final UndoRedoOperationControl operationControl = getOperationControl();
        operationControl.execute(operation);
    }

    /**
     * @return the operation controller.
     */
    @NotNull
    private UndoRedoOperationControl getOperationControl() {
        return operationControl;
    }

    /**
     * Handle the selected object.
     *
     * @param object the object
     */
    @FXThread
    public void notifySelected(@Nullable Object object) {
        selectFromViewport(object, false);
    }

    public void selectFromViewport(@Nullable Object object, boolean toggle) {

        if (object instanceof EditorLightNode) {
            object = ((EditorLightNode) object).getLight();
        }

        if (object instanceof EditorAudioNode) {
            object = ((EditorAudioNode) object).getAudioNode();
        }

        setIgnoreCameraMove(true);
        try {
            final ModelNodeTree modelNodeTree = getModelNodeTree();
            modelNodeTree.select(object, toggle);
        } finally {
            setIgnoreCameraMove(false);
        }
    }

    @NotNull
    protected abstract ES defaultState();

    /**
     * Handle the selected object from the Tree.
     *
     * @param object the object
     */
    @FXThread
    public void selectNodeFromTree(@Nullable final Object object) {

        final MA editorAppState = getEditorAppState();

        Object parent = null;
        Object element = null;

        if (object instanceof ModelNode<?>) {
            final ModelNode modelNode = (ModelNode) object;
            final ModelNode parentNode = modelNode.getParent();
            parent = parentNode == null ? null : parentNode.getElement();
            element = modelNode.getElement();
        } else {
            element = object;
        }

        if (element instanceof SceneLayer) {
            element = null;
        }

        Spatial spatial = null;

        if (element instanceof AudioNode) {
            final EditorAudioNode audioNode = editorAppState.getAudioNode((AudioNode) element);
            spatial = audioNode == null ? null : audioNode.getEditedNode();
        } else if (element instanceof Spatial) {
            spatial = (Spatial) element;
            parent = spatial.getParent();
        } else if (element instanceof Light) {
            spatial = editorAppState.getLightNode((Light) element);
        }

        if (spatial != null && (!LayerVisibility.isVisible(spatial) || !visibility.test(spatial))) {
            spatial = null;
        }

        updateSelection(spatial);

        if (spatial != null && !isIgnoreCameraMove() && !isVisibleOnEditor(spatial)) {
            editorAppState.moveCameraTo(spatial.getWorldTranslation());
        }

        final ModelPropertyEditor modelPropertyEditor = getModelPropertyEditor();
        if (selectedObjects().size() > 1) modelPropertyEditor.buildFor(null, null);
        else modelPropertyEditor.buildFor(element, parent);

        final EditingComponentContainer editingComponentContainer = getEditingComponentContainer();
        editingComponentContainer.showComponentFor(element);
    }

    private boolean isVisibleOnEditor(@NotNull final Spatial spatial) {

        final Camera camera = EDITOR.getCamera();

        final Vector3f position = spatial.getWorldTranslation();
        final Vector3f coordinates = camera.getScreenCoordinates(position, new Vector3f());

        return coordinates.z >= 0 && coordinates.z <= 1
                && coordinates.x >= 0 && coordinates.x < camera.getWidth()
                && coordinates.y >= 0 && coordinates.y < camera.getHeight();
    }

    /**
     * Update selection to 3D state.
     *
     * @param spatial the new selected object.
     */
    protected void updateSelection(@Nullable final Spatial spatial) {

        var items = getModelNodeTree().getTreeView().getSelectionModel().getSelectedItems();
        var objects = items.stream().filter(java.util.Objects::nonNull).map(item -> item.getValue().getElement())
                .filter(Spatial.class::isInstance).map(Spatial.class::cast)
                .filter(s -> s != currentModel && !(s instanceof SceneLayer) && LayerVisibility.isVisible(s) && visibility.test(s))
                .toList();
        selectedObjects.set(TransformBatch.roots(objects));
        // Single lights and audio sources use editor proxies. Groups work on the visible spatial roots.
        List<Spatial> selection = items.size() > 1 ? selectedObjects() :
                spatial == null ? List.of() : List.of(spatial);
        editorAppState.updateSelection(selection);
        multiInspector.refresh();
    }

    private final ReadOnlyObjectWrapper<List<Spatial>> selectedObjects = new ReadOnlyObjectWrapper<>(List.of());

    public ReadOnlyObjectProperty<List<Spatial>> selectedObjectsProperty() {
        return selectedObjects.getReadOnlyProperty();
    }

    /** Structural edits operate on the highest selected ancestor once. Never remove the document root. */
    public List<Spatial> selectedObjects() {
        return selectedObjects.get();
    }

    public void selectObjects(List<Spatial> objects) {
        setIgnoreCameraMove(true);
        try {
            getModelNodeTree().selectAll(objects);
        } finally {
            setIgnoreCameraMove(false);
        }
    }

    /** Shift adds to a marquee, Ctrl toggles membership. */
    public void selectRegion(List<Spatial> hits, boolean add, boolean toggle) {
        if (!add && !toggle) {
            selectObjects(hits);
            return;
        }
        var merged = new LinkedHashSet<>(selectedObjects());
        for (Spatial hit : hits) {
            if (!toggle || !merged.remove(hit)) merged.add(hit);
        }
        selectObjects(List.copyOf(merged));
    }

    public boolean canAddObjects() {
        return currentModel instanceof Node && !(currentModel instanceof AssetLinkNode);
    }

    public void addObject(Primitive primitive) {
        if (!canAddObjects()) return;
        var root = (Node) currentModel;
        editHierarchy(() -> {
            var created = primitive.create(EDITOR.getAssetManager(), root);
            var focus = editorAppState.capturePose().center();
            if (primitive == Primitive.FLOOR) focus.y -= .05f;
            created.setLocalTranslation(root.worldToLocal(focus, new Vector3f()));
            SceneLayer.setLayer(getDefaultLayer(this), created);
            return HierarchyEdit.insert(root, created);
        });
    }

    public void dropToFloor() {
        var model = currentModel;
        var mask = visibility;
        transform(batch -> batch.dropToFloor(model, mask));
    }

    public void hideSelection() {
        if (selectedObjects().isEmpty()) return;
        applyVisibility(visibility.hide(selectedObjects()));
        selectObjects(List.of());
    }

    public void isolateSelection() {
        if (selectedObjects().isEmpty()) return;
        var selected = selectedObjects();
        try {
            var root = currentModel;
            applyVisibility(EXECUTOR_MANAGER.onRenderThread(() -> ViewportVisibility.isolate(root, selected)));
        } catch (IOException error) {
            handleException(LOGGER, this, error);
        }
    }

    public void showAll() {
        if (visibility.hidden().isEmpty()) return;
        applyVisibility(ViewportVisibility.ALL);
        selectNodeFromTree(getModelNodeTree().getSelected());
    }

    private void applyVisibility(ViewportVisibility mask) {
        visibility = mask;
        revealHidden.setVisible(!mask.hidden().isEmpty());
        EXECUTOR_MANAGER.addEditorThreadTask(() -> editorAppState.setVisibility(mask));
    }

    public void selectInstances(AssetLinkNode selected) {
        var key = Prefabs.source(selected);
        var root = currentModel;
        var mask = visibility;
        EXECUTOR_MANAGER.addEditorThreadTask(() -> {
            var instances = SceneSelection.matching(root, item -> item instanceof AssetLinkNode link
                    && link.getAssetLoaderKeys().size() == 1 && key.equals(Prefabs.source(link)) && mask.test(item));
            EXECUTOR_MANAGER.addFXTask(() -> {
                if (currentModel == root && visibility == mask) selectObjects(instances);
            });
        });
    }

    public void groupSelection() {
        var selection = selectedObjects();
        editHierarchy(() -> HierarchyEdit.group(selection));
    }

    public void ungroupSelection() {
        var selection = selectedObjects();
        if (selection.size() != 1 || !(selection.getFirst() instanceof Node group)) return;
        editHierarchy(() -> HierarchyEdit.ungroup(group));
    }

    public void reparent(Spatial item, Node parent) {
        var selection = selectedObjects();
        var moved = selection.contains(item) ? selection : List.of(item);
        editHierarchy(() -> HierarchyEdit.reparent(moved, parent));
    }

    public void duplicateSelection() {
        var selection = selectedObjects();
        if (!selection.isEmpty()) editHierarchy(() -> HierarchyEdit.duplicate(selection));
    }

    public void deleteSelection() {
        var selection = selectedObjects();
        if (!selection.isEmpty()) editHierarchy(() -> HierarchyEdit.remove(selection));
    }

    protected final void editHierarchy(Callable<HierarchyEdit> plan) {
        try {
            var edit = EXECUTOR_MANAGER.onRenderThread(() -> {
                editorAppState.cancelDrag();
                return plan.call();
            });
            execute(new HierarchyOperation(edit));
        } catch (IOException | RuntimeException error) {
            handleException(LOGGER, this, error);
        }
    }

    public void transform(Consumer<TransformBatch> edit) {
        try {
            var batch = EXECUTOR_MANAGER.onRenderThread(() -> editorAppState.transform(edit));
            commitTransform(batch);
        } catch (IOException error) {
            handleException(LOGGER, this, error);
        }
    }

    public void commitTransform(TransformBatch batch) {
        if (!batch.changed()) return;
        operationControl.recordApplied(new TransformOperation(batch));
        notifyTransformed();
    }

    public SceneSnapshot snapshot() throws IOException {
        var project = EditorConfig.getInstance().getCurrentAsset();
        var model = getCurrentModel();
        return EXECUTOR_MANAGER.onRenderThread(() -> {
            editorAppState.cancelDrag();
            return SceneSnapshot.export(project, model, EDITOR.getCamera());
        });
    }

    public void cancelTransform() {
        EXECUTOR_MANAGER.addEditorThreadTask(editorAppState::cancelDrag);
    }

    private MenuButton addObjectsButton;
    private Button revealHidden;
    private ViewportVisibility visibility = ViewportVisibility.ALL;
    private ToggleButton snapButton;
    private ToggleButton localButton;
    private SnapSettings snapping = SnapSettings.DEFAULT;
    private boolean localAxes;

    public SnapSettings snapping() { return snapping; }
    public boolean localAxes() { return localAxes; }

    public void setSnapping(SnapSettings settings) {
        snapping = settings;
        editorAppState.setSnapping(settings);
        snapButton.setSelected(settings.enabled());
        if (editorState != null) editorState.setSnapping(settings);
    }

    public void setLocalAxes(boolean local) {
        localAxes = local;
        editorAppState.setLocalAxes(local);
        localButton.setSelected(local);
        if (editorState != null) editorState.setLocalAxes(local);
    }

    @Override
    public ViewportPane viewport() {
        return editorAreaPane;
    }

    @Override
    protected void writeFile(Path file) throws IOException {
        var model = getCurrentModel();
        EXECUTOR_MANAGER.onRenderThread(() -> {
            editorAppState.cancelDrag();
            NodeUtils.visitGeometry(model, geometry -> saveIfNeedTextures(geometry.getMaterial()));
            try (var output = Files.newOutputStream(file)) {
                LayerVisibility.export(model, output);
            }
            return null;
        });
    }

    @Override
    protected boolean needToolbar() {
        return true;
    }

    @Override
    @FXThread
    public void historyChanged(boolean dirty) {
        setDirty(dirty);
    }

    @Override
    protected void onSaved() {
        operationControl.markSaved();
    }

    private void addTool(HBox container, ToggleGroup group, TransformType type,
                         javafx.scene.Node icon, String text) {
        var button = new ToggleButton("", icon);
        button.setId("tool-" + type.name().toLowerCase(java.util.Locale.ROOT));
        button.setAccessibleText(text);
        button.setTooltip(new Tooltip(text));
        button.setToggleGroup(group);
        button.setUserData(type);
        button.getStyleClass().add(CSSClasses.FILE_EDITOR_TOOLBAR_BUTTON);
        if (icon instanceof ImageView) DynamicIconSupport.addSupport(button);
        container.getChildren().add(button);
        tools.put(type, button);
    }

    private void createTools(HBox container) {
        tools = new EnumMap<>(TransformType.class);
        var group = new ToggleGroup();
        var pointer = new SVGPath();
        pointer.setContent("M 1 1 L 14 9 L 8 10 L 5 16 Z");
        pointer.getStyleClass().add("selection-pointer");
        addTool(container, group, TransformType.NONE, pointer, "Select without handles (Q)");
        addTool(container, group, TransformType.MOVE_TOOL, new ImageView(Icons.MOVE_16),
                Messages.SCENE_FILE_EDITOR_ACTION_MOVE_TOOL + " (W)");
        addTool(container, group, TransformType.ROTATE_TOOL, new ImageView(Icons.ROTATION_16),
                Messages.SCENE_FILE_EDITOR_ACTION_ROTATION_TOOL + " (E)");
        addTool(container, group, TransformType.SCALE_TOOL, new ImageView(Icons.SCALE_16),
                Messages.SCENE_FILE_EDITOR_ACTION_SCALE_TOOL + " (R)");
        tools.get(TransformType.MOVE_TOOL).setSelected(true);
        group.selectedToggleProperty().addListener((property, before, after) -> {
            if (after == null) {
                group.selectToggle(before);
                return;
            }
            var type = (TransformType) after.getUserData();
            editorAppState.setTransformType(type);
            if (editorState != null) editorState.setTransformationType(type.ordinal());
        });
    }

    @Override
    protected void createToolbar(@NotNull final HBox container) {
        FXUtils.addToPane(createSaveAction(), container);
        var add = new MenuButton("+ Add");
        add.setId("add-object");
        add.setTooltip(new Tooltip("Add an object at the camera target"));
        for (var primitive : Primitive.values()) {
            var item = new MenuItem(primitive.label());
            item.setOnAction(event -> addObject(primitive));
            add.getItems().add(item);
        }
        add.getStyleClass().add("scene-control");
        container.getChildren().add(add);
        addObjectsButton = add;

        final ToggleButton selectionButton = new ToggleButton();
        this.selectionButton = selectionButton;
        selectionButton.setTooltip(new Tooltip(Messages.SCENE_FILE_EDITOR_ACTION_SELECTION));
        selectionButton.setGraphic(new ImageView(Icons.CUBE_16));
        selectionButton.setSelected(true);
        selectionButton.selectedProperty().addListener((observable, oldValue, newValue) ->
                changeSelectionVisible(newValue));

        final ToggleButton gridButton = new ToggleButton();
        this.gridButton = gridButton;
        gridButton.setTooltip(new Tooltip(Messages.SCENE_FILE_EDITOR_ACTION_GRID));
        gridButton.setGraphic(new ImageView(Icons.PLANE_16));
        gridButton.setSelected(true);
        gridButton.selectedProperty().addListener((observable, oldValue, newValue) ->
                changeGridVisible(newValue));

        final ToggleButton statisticsButton = new ToggleButton();
        this.statisticsButton = statisticsButton;
        statisticsButton.setId("statistics-toggle");
        statisticsButton.setTooltip(new Tooltip(Messages.SCENE_FILE_EDITOR_ACTION_STATISTICS));
        statisticsButton.setGraphic(new ImageView(Icons.STATISTICS_16));
        statisticsButton.setSelected(true);
        statisticsButton.selectedProperty().addListener((observable, oldValue, newValue) ->
                changeStatisticsVisible(newValue));

        DynamicIconSupport.addSupport(selectionButton, gridButton, statisticsButton);
        FXUtils.addClassesTo(selectionButton, gridButton, statisticsButton, CSSClasses.FILE_EDITOR_TOOLBAR_BUTTON);
        container.getChildren().addAll(selectionButton, gridButton, statisticsButton);
        createTools(container);
        snapButton = new ToggleButton("Snap");
        snapButton.setTooltip(new Tooltip("Snap drags to increments. Hold Ctrl to invert. Configure in Scene."));
        snapButton.setOnAction(event -> setSnapping(snapping.toggle()));
        localButton = new ToggleButton("Local");
        localButton.setTooltip(new Tooltip("Use the first selected object's axes for translation and rotation"));
        localButton.setOnAction(event -> setLocalAxes(localButton.isSelected()));
        FXUtils.addClassesTo(snapButton, localButton, "scene-control");
        container.getChildren().addAll(snapButton, localButton);
    }

    private void handlePointer(MouseEvent event) {
        if (!(event.getTarget() instanceof ImageView)) return;
        var button = event.getButton();
        if (button != MouseButton.PRIMARY && button != MouseButton.SECONDARY) return;
        var position = editorAreaPane.toCameraPoint(event.getSceneX(), event.getSceneY());
        var point = new Vector2f((float) position.getX(), (float) position.getY());
        boolean primary = button == MouseButton.PRIMARY;
        boolean shift = event.isShiftDown();
        boolean shortcut = event.isShortcutDown();
        var type = event.getEventType();
        EXECUTOR_MANAGER.addEditorThreadTask(() -> {
            if (type == MouseEvent.MOUSE_PRESSED) editorAppState.press(point, primary, shift, shortcut);
            else if (type == MouseEvent.MOUSE_DRAGGED) editorAppState.movePointer(point, shortcut);
            else editorAppState.release(point, primary, shift, shortcut);
        });
    }

    @Override
    protected void createContent(@NotNull final StackPane root) {
        final Consumer<Object> selectionNodeHandler = this::selectNodeFromTree;

        final ViewportPane editorAreaPane = new ViewportPane();
        this.editorAreaPane = editorAreaPane;
        editorAreaPane.addEventFilter(MouseEvent.MOUSE_PRESSED, this::handlePointer);
        editorAreaPane.addEventFilter(MouseEvent.MOUSE_DRAGGED, this::handlePointer);
        editorAreaPane.addEventFilter(MouseEvent.MOUSE_RELEASED, this::handlePointer);
        editorAreaPane.setOnDragOver(this::dragOver);
        editorAreaPane.setOnDragDropped(this::dragDropped);

        final VBox statsContainer = new VBox();
        this.statsContainer = statsContainer;
        statsContainer.setMouseTransparent(true);
        statsContainer.prefHeightProperty().bind(editorAreaPane.heightProperty());

        final ModelNodeTree modelNodeTree = new ModelNodeTree(selectionNodeHandler, this);
        this.modelNodeTree = modelNodeTree;
        modelNodeTree.prefHeightProperty().bind(root.heightProperty());

        final ModelPropertyEditor modelPropertyEditor = new ModelPropertyEditor(this);
        this.modelPropertyEditor = modelPropertyEditor;
        modelPropertyEditor.prefHeightProperty().bind(root.heightProperty());

        multiInspector = new MultiTransformInspector(this);
        propertyEditorObjectsContainer = new VBox(multiInspector);
        VBox.setVgrow(multiInspector, Priority.ALWAYS);
        modelPropertyEditor.visibleProperty().bind(multiInspector.visibleProperty().not()
                .or(modelPropertyEditor.parentProperty().isNotEqualTo(propertyEditorObjectsContainer)));
        modelPropertyEditor.managedProperty().bind(modelPropertyEditor.visibleProperty());
        modelNodeTreeEditingContainer = new VBox();
        modelNodeTreeObjectsContainer = new VBox();

        editingComponentContainer = new EditingComponentContainer(this, this);
        editingComponentContainer.addComponent(new TerrainEditingComponent());

        scriptingComponent = new EditorScriptingComponent(this::refreshTree);

        final SplitPane objectsSplitContainer = new SplitPane(modelNodeTreeObjectsContainer, propertyEditorObjectsContainer);
        objectsSplitContainer.prefHeightProperty().bind(root.heightProperty());
        objectsSplitContainer.prefWidthProperty().bind(root.widthProperty());

        final SplitPane editingSplitContainer = new SplitPane(modelNodeTreeEditingContainer, editingComponentContainer);
        editingSplitContainer.prefHeightProperty().bind(root.heightProperty());
        editingSplitContainer.prefWidthProperty().bind(root.widthProperty());

        final EditorToolSplitPane mainSplitContainer = new EditorToolSplitPane(JFX_APPLICATION.getScene(), root);
        this.mainSplitContainer = mainSplitContainer;

        final EditorToolComponent editorToolComponent = new EditorToolComponent(mainSplitContainer, 1);
        this.editorToolComponent = editorToolComponent;
        editorToolComponent.prefHeightProperty().bind(root.heightProperty());
        editorToolComponent.addComponent(objectsSplitContainer, Messages.SCENE_FILE_EDITOR_TOOL_OBJECTS);
        editorToolComponent.addComponent(editingSplitContainer, Messages.SCENE_FILE_EDITOR_TOOL_EDITING);
        editorToolComponent.addComponent(scriptingComponent, Messages.SCENE_FILE_EDITOR_TOOL_SCRIPTING);
        editorToolComponent.addChangeListener((observable, oldValue, newValue) -> processChangeTool(oldValue, newValue));

        mainSplitContainer.initFor(editorToolComponent, editorAreaPane);

        FXUtils.addToPane(mainSplitContainer, root);
        FXUtils.addToPane(statsContainer, editorAreaPane);
        revealHidden = new Button("Show all hidden objects");
        revealHidden.setId("reveal-hidden");
        revealHidden.setVisible(false);
        revealHidden.setOnAction(event -> showAll());
        revealHidden.getStyleClass().add("inspector-action");
        StackPane.setAlignment(revealHidden, Pos.TOP_LEFT);
        StackPane.setMargin(revealHidden, new Insets(10));
        editorAreaPane.getChildren().add(revealHidden);
        FXUtils.addClassTo(editorAreaPane, CSSClasses.FILE_EDITOR_EDITOR_AREA);
        FXUtils.addClassTo(mainSplitContainer, CSSClasses.FILE_EDITOR_MAIN_SPLIT_PANE);
        FXUtils.addClassTo(objectsSplitContainer, editingSplitContainer, CSSClasses.FILE_EDITOR_TOOL_SPLIT_PANE);
        FXUtils.addClassTo(statsContainer, CSSClasses.SCENE_EDITOR_STATS_CONTAINER);
        FXUtils.addClassTo(modelNodeTree.getTreeView(), CSSClasses.TRANSPARENT_TREE_VIEW);

        root.heightProperty().addListener((observableValue, oldValue, newValue) -> calcVSplitSize(objectsSplitContainer));
        root.heightProperty().addListener((observableValue, oldValue, newValue) -> calcVSplitSize(editingSplitContainer));
    }

    /**
     * Refresh tree.
     */
    protected void refreshTree() {

        final M currentModel = getCurrentModel();

        final ModelNodeTree modelNodeTree = getModelNodeTree();
        modelNodeTree.fill(currentModel);
    }

    /**
     * Gets editor tool component.
     *
     * @return the editor tool component.
     */
    @NotNull
    protected EditorToolComponent getEditorToolComponent() {
        return notNull(editorToolComponent);
    }

    /**
     * Process change tool.
     *
     * @param oldValue the old value
     * @param newValue the new value
     */
    protected void processChangeTool(@Nullable final Number oldValue, @NotNull final Number newValue) {

        final ModelNodeTree modelNodeTree = getModelNodeTree();
        final ModelPropertyEditor modelPropertyEditor = getModelPropertyEditor();
        final EditingComponentContainer editingComponentContainer = getEditingComponentContainer();

        final VBox propertyEditorParent = (VBox) modelPropertyEditor.getParent();
        final VBox modelNodeTreeParent = (VBox) modelNodeTree.getParent();

        if (propertyEditorParent != null) {
            FXUtils.removeFromParent(modelPropertyEditor, propertyEditorParent);
        }

        if (modelNodeTreeParent != null) {
            FXUtils.removeFromParent(modelNodeTree, modelNodeTreeParent);
        }

        final int oldIndex = oldValue == null ? -1 : oldValue.intValue();
        final int newIndex = newValue.intValue();

        final VBox propertyContainer = getPropertyEditorObjectsContainer();

        if (newIndex == OBJECTS_TOOL) {
            FXUtils.addToPane(modelPropertyEditor, propertyContainer);
            FXUtils.addToPane(modelNodeTree, getModelNodeTreeObjectsContainer());
            modelPropertyEditor.rebuild();
        } else if (newIndex == EDITING_TOOL) {
            FXUtils.addToPane(modelNodeTree, getModelNodeTreeEditingContainer());
            editingComponentContainer.notifyShowed();
        }

        if (oldIndex == EDITING_TOOL) {
            editingComponentContainer.notifyHided();
        }

        final MA editorAppState = getEditorAppState();
        editorAppState.changeEditingMode(newIndex == EDITING_TOOL);
    }

    /**
     * Handle dropped files to editor.
     */
    private void dragDropped(@NotNull final DragEvent dragEvent) {
        UIUtils.handleDroppedFile(dragEvent, FileExtensions.JME_OBJECT, this, dragEvent, AbstractSceneFileEditor::addNewModel);
        UIUtils.handleDroppedFile(dragEvent, FileExtensions.JME_MATERIAL, this, dragEvent, AbstractSceneFileEditor::applyMaterial);
    }

    /**
     * Handle drag over.
     */
    private void dragOver(@NotNull final DragEvent dragEvent) {
        UIUtils.acceptIfHasFile(dragEvent, ACCEPTED_FILES);
    }

    /**
     * Apply a new material from an asset tree.
     *
     * @param dragEvent the drag event.
     * @param file      the file.
     */
    private void applyMaterial(@NotNull final DragEvent dragEvent, @NotNull final Path file) {

        final Path assetFile = notNull(getAssetFile(file), "Not found asset file for " + file);
        final String assetPath = toAssetPath(assetFile);

        final MaterialKey materialKey = new MaterialKey(assetPath);

        var point = viewport().toCameraPoint(dragEvent.getSceneX(), dragEvent.getSceneY());
        float sceneX = (float) point.getX();
        float sceneY = (float) point.getY();

        EXECUTOR_MANAGER.addEditorThreadTask(() -> {

            final MA editorAppState = getEditorAppState();
            final Geometry geometry = editorAppState.getGeometryByScreenPos(sceneX, sceneY);
            if (geometry == null) return;

            final AssetManager assetManager = EDITOR.getAssetManager();
            final Material material = assetManager.loadAsset(materialKey);

            final ModelPropertyOperation<Geometry, Material> operation =
                    new ModelPropertyOperation<>(geometry, Messages.MODEL_PROPERTY_MATERIAL, material, geometry.getMaterial());

            operation.setApplyHandler(Geometry::setMaterial);

            execute(operation);
        });
    }

    /**
     * Add a new model from an asset tree.
     *
     * @param dragEvent the drag event.
     * @param file      the file.
     */
    private void addNewModel(@NotNull final DragEvent dragEvent, @NotNull final Path file) {

        final M currentModel = getCurrentModel();
        if (!(currentModel instanceof Node)) return;

        final Path assetFile = notNull(getAssetFile(file), "Not found asset file for " + file);
        final String assetPath = toAssetPath(assetFile);

        final ModelKey modelKey = new ModelKey(assetPath);
        var point = viewport().toCameraPoint(dragEvent.getSceneX(), dragEvent.getSceneY());
        float sceneX = (float) point.getX();
        float sceneY = (float) point.getY();

        EXECUTOR_MANAGER.addEditorThreadTask(() -> {

            final MA editorAppState = getEditorAppState();
            final SceneLayer defaultLayer = getDefaultLayer(this);

            final AssetManager assetManager = EDITOR.getAssetManager();
            final Spatial loadedModel = assetManager.loadModel(modelKey);

            final AssetLinkNode assetLinkNode = new AssetLinkNode(modelKey);
            assetLinkNode.attachLinkedChild(loadedModel, modelKey);
            assetLinkNode.setUserData(LOADED_MODEL_KEY, true);

            if (defaultLayer != null) {
                SceneLayer.setLayer(defaultLayer, assetLinkNode);
            }

            assetLinkNode.setLocalTranslation(editorAppState.getScenePosByScreenPos(sceneX, sceneY));

            execute(new AddChildOperation(assetLinkNode, (Node) currentModel));
        });
    }

    /**
     * Calc v split size.
     *
     * @param splitContainer the split container
     */
    static void calcVSplitSize(@NotNull final SplitPane splitContainer) {
        splitContainer.setDividerPosition(0, 0.3);
    }

    /**
     * Handle changing select visibility.
     */
    private void changeSelectionVisible(@NotNull final Boolean newValue) {
        if (isIgnoreListeners()) return;

        final MA editorAppState = getEditorAppState();
        editorAppState.updateShowSelection(newValue);

        final ES editorState = getEditorState();
        if (editorState != null) editorState.setEnableSelection(newValue);
    }

    /**
     * Handle changing grid visibility.
     */
    private void changeGridVisible(@NotNull final Boolean newValue) {
        if (isIgnoreListeners()) return;

        final MA editorAppState = getEditorAppState();
        editorAppState.updateShowGrid(newValue);

        final ES editorState = getEditorState();
        if (editorState != null) editorState.setEnableGrid(newValue);
    }

    /**
     * Handle changing statistics visibility.
     */
    private void changeStatisticsVisible(@NotNull final Boolean newValue) {
        if (isIgnoreListeners()) return;

        statsAppState.show(newValue);

        final ES editorState = getEditorState();
        if (editorState != null) editorState.setShowStatistics(newValue);
    }

    /** A group gesture updates the inspector once, regardless of which member has focus. */
    @FromAnyThread
    public void notifyTransformed() {
        EXECUTOR_MANAGER.addFXTask(() -> {
            if (multiInspector.isVisible()) multiInspector.refresh();
            else getModelPropertyEditor().syncCurrent();
        });
    }

    @NotNull
    @Override
    public Node getCursorNode() {
        return getEditorAppState().getCursorNode();
    }

    @NotNull
    @Override
    public Node getMarkersNode() {
        return getEditorAppState().getMarkersNode();
    }
}
