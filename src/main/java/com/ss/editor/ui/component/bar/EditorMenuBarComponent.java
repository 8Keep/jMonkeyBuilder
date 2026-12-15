package com.ss.editor.ui.component.bar;

import javafx.application.Platform;
import com.ss.editor.ui.component.editor.FileEditor;
import javafx.beans.InvalidationListener;
import com.ss.editor.ui.event.impl.ChangedCurrentAssetFolderEvent;
import com.ss.editor.JFXApplication;
import com.ss.editor.Messages;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.manager.ResourceManager;
import com.ss.editor.manager.WorkspaceManager;
import com.ss.editor.util.EditorUtil;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import com.ss.editor.ui.component.ScreenComponent;
import com.ss.editor.ui.component.bar.action.*;
import com.ss.editor.ui.component.editor.area.EditorAreaComponent;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import com.ss.editor.ui.css.CSSIds;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.RequestedRefreshAssetEvent;
import com.ss.editor.ui.navigation.SearchPalette;
import com.ss.editor.ui.navigation.SearchPalette.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import javafx.scene.control.*;
import javafx.scene.input.KeyCombination;

/** One command definition supplies the menu, shortcut and searchable command palette. */
public final class EditorMenuBarComponent extends MenuBar implements ScreenComponent {
    private record Command(MenuItem item, BooleanSupplier enabled) {
        Result result() {
            var shortcut = item.getAccelerator();
            return new Result(item.getText(), shortcut == null ? "" : shortcut.getDisplayText(), item::fire);
        }
    }

    private final EditorAreaComponent area;
    private final List<Command> commands = new ArrayList<>();

    public EditorMenuBarComponent(EditorAreaComponent area, PerformanceMonitor monitor) {
        this.area = area;
        setId(CSSIds.EDITOR_MENU_BAR_COMPONENT);
        var file = new Menu(Messages.EDITOR_MENU_FILE);
        file.getItems().addAll(register(new OpenAssetAction(), () -> true), new ReopenAssetMenu(),
                new SeparatorMenuItem(),
                action("Save", "Shortcut+S", () -> area.getCurrentEditor().save(),
                        () -> area.getCurrentEditor() != null && area.getCurrentEditor().isDirty()),
                action("Save all", "Shortcut+Shift+S", area::saveAll, () -> !area.getTabs().isEmpty()),
                action("Restore deleted asset", "Shortcut+Shift+T", this::restore, this::hasProject),
                action("Close tab", "Shortcut+W", area::closeCurrent, () -> area.getCurrentEditor() != null),
                action("Close all", "Shortcut+Shift+W", area::closeAll, () -> !area.getTabs().isEmpty()),
                new SeparatorMenuItem(), new ExitAction());

        var navigate = new Menu("Navigate");
        navigate.getItems().addAll(
                action("Quick open asset", "Shortcut+P", this::quickOpen, this::hasProject),
                action("Find scene object", "Shortcut+Shift+F", this::findObject, this::hasScene),
                action("Frame selection", "Shortcut+F", () -> sceneEditor().frame(true), this::hasScene),
                action("Frame entire scene", "Shortcut+Home", () -> sceneEditor().frame(false), this::hasScene),
                bookmarks(), new SeparatorMenuItem(),
                action("Command palette", "Shortcut+Shift+P", this::showCommands, () -> true));
        var view = new Menu("View");
        view.getItems().addAll(action("Performance monitor", "F8", monitor::toggle, () -> true),
                deliveryRates(), action("Refresh assets", "F5",
                    () -> FXEventManager.getInstance().notify(new RequestedRefreshAssetEvent()), this::hasProject),
                register(new OpenSettingsAction(), () -> true));
        var help = new Menu(Messages.EDITOR_MENU_HELP);
        help.getItems().add(register(new AboutAction(), () -> true));
        getMenus().addAll(file, navigate, view, help);
        getMenus().forEach(menu -> menu.setOnShowing(event -> refreshEnabled()));
        InvalidationListener dirty = observable -> refreshEnabled();
        area.getSelectionModel().selectedItemProperty().addListener((property, before, after) -> {
            if (before != null) ((FileEditor) before.getUserData()).dirtyProperty().removeListener(dirty);
            if (after != null) area.getCurrentEditor().dirtyProperty().addListener(dirty);
            refreshEnabled();
        });
        FXEventManager.getInstance().addEventHandler(RequestedRefreshAssetEvent.EVENT_TYPE, event -> refreshEnabled());
        FXEventManager.getInstance().addEventHandler(ChangedCurrentAssetFolderEvent.EVENT_TYPE,
                event -> refreshEnabled());
        area.getTabs().addListener((InvalidationListener) observable -> refreshEnabled());
        refreshEnabled();
    }

    private boolean hasProject() {
        return EditorConfig.getInstance().getCurrentAsset() != null;
    }

    private AbstractSceneFileEditor<?, ?, ?, ?> sceneEditor() {
        return area.getCurrentEditor() instanceof AbstractSceneFileEditor<?, ?, ?, ?> scene ? scene : null;
    }

    private boolean hasScene() { return sceneEditor() != null; }

    private MenuItem action(String label, String shortcut, Runnable handler, BooleanSupplier enabled) {
        var item = new MenuItem(label);
        item.setAccelerator(KeyCombination.valueOf(shortcut));
        item.setOnAction(event -> {
            if (enabled.getAsBoolean()) handler.run();
        });
        return register(item, enabled);
    }

    private MenuItem register(MenuItem item, BooleanSupplier enabled) {
        commands.add(new Command(item, enabled));
        return item;
    }

    private void refreshEnabled() {
        commands.forEach(command -> command.item().setDisable(!command.enabled().getAsBoolean()));
    }

    private Menu bookmarks() {
        var menu = new Menu("Camera bookmarks");
        for (int slot = 1; slot <= 3; slot++) {
            int number = slot;
            menu.getItems().addAll(
                    action("Save camera " + number, "Shortcut+Shift+" + number,
                            () -> sceneEditor().saveBookmark(number).thenRunAsync(this::refreshEnabled, Platform::runLater), this::hasScene),
                    action("Recall camera " + number, "Shortcut+" + number,
                            () -> sceneEditor().restoreBookmark(number), () -> hasScene() && sceneEditor().hasBookmark(number)));
        }
        return menu;
    }

    private Menu deliveryRates() {
        var menu = new Menu("Viewport delivery");
        var group = new ToggleGroup();
        for (int rate : new int[]{0, 30, 60, 120}) {
            var option = new RadioMenuItem(rate == 0 ? "Unrestricted" : rate + " fps");
            option.setToggleGroup(group);
            option.setSelected(rate == 0);
            option.setOnAction(event -> JFXApplication.getInstance().getSceneProcessor().setDeliveryRate(rate));
            menu.getItems().add(option);
        }
        return menu;
    }

    private void restore() {
        var trash = WorkspaceManager.trash(EditorConfig.getInstance().getCurrentAsset());
        var time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
        var entries = ExecutorManager.getInstance().supplyAsync(() -> {
            try {
                return trash.entries().stream().map(entry -> new Result(entry.original().toString(),
                        time.format(entry.removed()), () -> {
                            try {
                                trash.restore(entry);
                            } catch (IOException error) {
                                EditorUtil.handleException(null, this, error);
                            }
                        })).toList();
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
        });
        new SearchPalette(getScene().getWindow(), "Restore deleted asset", "Search the editor trash…",
                query -> entries.thenApply(items -> items.stream().filter(Result.matching(query)).toList())).show();
    }

    private void quickOpen() {
        var root = EditorConfig.getInstance().getCurrentAsset();
        var ready = ResourceManager.getInstance().indexReady();
        new SearchPalette(getScene().getWindow(), "Quick open asset", "Search by name, extension or folder…",
                query -> ready.thenCompose(index -> ExecutorManager.getInstance().supplyAsync(() ->
                        index.search(query, 60).stream().map(path ->
                                new Result(path, "", () -> area.open(root.resolve(path)))).toList()))).show();
    }

    private void findObject() {
        var objects = sceneEditor().sceneObjects();
        new SearchPalette(getScene().getWindow(), "Find scene object", "Search by name, parent or type…",
                query -> objects.thenCompose(items -> ExecutorManager.getInstance().supplyAsync(() ->
                        items.stream().filter(Result.matching(query)).limit(60).toList()))).show();
    }

    private void showCommands() {
        refreshEnabled();
        var available = commands.stream().filter(command -> command.enabled().getAsBoolean())
                .map(Command::result).toList();
        new SearchPalette(getScene().getWindow(), "Command palette", "Type a command…",
                query -> CompletableFuture.completedFuture(available.stream().filter(Result.matching(query)).toList()))
                .show();
    }

    @Override public String getComponentId() { return "EditorMenuBarComponent"; }
}
