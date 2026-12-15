package com.ss.editor.ui.component.asset.tree.context.menu.action;

import com.ss.editor.JFXApplication;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.manager.WorkspaceManager;
import com.ss.editor.ui.Icons;
import com.ss.editor.ui.component.asset.tree.resource.ResourceElement;
import com.ss.editor.ui.component.editor.area.EditorAreaComponent;
import com.ss.editor.util.EditorUtil;
import java.io.IOException;
import java.nio.file.Path;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;

/** Deleting a model never deletes materials that other models might share. */
public final class DeleteFileAction extends MenuItem {
    public DeleteFileAction(ResourceElement element) {
        super("Move to editor trash…", new ImageView(Icons.REMOVE_12));
        setOnAction(event -> remove(element.getFile()));
    }

    private void remove(Path file) {
        Path root = EditorConfig.getInstance().getCurrentAsset();
        if (root == null || file.equals(root) || !file.startsWith(root)) return;
        var scene = JFXApplication.getInstance().getScene();
        EditorAreaComponent area = scene.findComponent(EditorAreaComponent.ID);
        var move = new ButtonType("Move to trash");
        var dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Use File → Restore deleted asset to recover it. Referenced files stay in the project.",
                ButtonType.CANCEL, move);
        dialog.initOwner(scene.getWindow());
        dialog.setHeaderText("Move " + root.relativize(file) + " to the editor trash?");
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != move || !area.confirmRemoval(file)) return;
        try {
            WorkspaceManager.trash(root).move(file);
            area.closeRemoved(file);
        } catch (IOException error) {
            EditorUtil.handleException(null, this, error);
        }
    }
}
