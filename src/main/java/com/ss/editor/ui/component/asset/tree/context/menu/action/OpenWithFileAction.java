package com.ss.editor.ui.component.asset.tree.context.menu.action;

import com.ss.editor.Messages;
import com.ss.editor.ui.component.asset.tree.resource.ResourceElement;
import com.ss.editor.ui.component.editor.EditorRegistry;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.RequestedOpenFileEvent;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

public final class OpenWithFileAction extends Menu {
    public OpenWithFileAction(ResourceElement element) {
        super(Messages.ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_OPEN_WITH_FILE);
        for (var description : EditorRegistry.getInstance().available(element.getFile())) {
            var item = new MenuItem(description.name());
            item.setOnAction(event -> {
                var request = new RequestedOpenFileEvent();
                request.setFile(element.getFile());
                request.setDescription(description);
                FXEventManager.getInstance().notify(request);
            });
            getItems().add(item);
        }
    }
}
