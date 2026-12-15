package com.ss.editor.ui.component.bar.action;

import com.ss.editor.JFXApplication;
import com.ss.editor.Messages;
import javafx.scene.control.MenuItem;

public final class ExitAction extends MenuItem {
    public ExitAction() {
        super(Messages.EDITOR_MENU_FILE_EXIT);
        setOnAction(event -> JFXApplication.getInstance().requestExit());
    }
}
