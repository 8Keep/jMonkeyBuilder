package com.ss.editor.ui.component.bar.action;

import java.nio.file.Files;
import java.nio.file.Path;
import javafx.scene.control.MenuItem;

public final class ReopenAssetAction extends MenuItem {
    public ReopenAssetAction(Path folder) {
        super(folder.toString());
        setDisable(!Files.isDirectory(folder));
        setOnAction(event -> OpenAssetAction.open(folder));
    }
}
