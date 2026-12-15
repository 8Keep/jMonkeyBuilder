package com.ss.editor;

import com.jme3.export.binary.BinaryExporter;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.control.transform.SnapSettings;
import com.ss.editor.extension.scene.SceneNode;
import com.ss.editor.ui.component.editor.area.EditorAreaComponent;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.ChangedCurrentAssetFolderEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.scene.Node;
import javafx.scene.control.MenuButton;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;

/** Reopen uses the first process's saved preferences, workspace and assets without an open request. */
public final class SessionSmoke {
    public static void main(String[] args) { WindowScenario.run(Session.class); }

    public static final class Session extends WindowScenario {
        private enum Step { OPEN, TOOL, DUPLICATE, SAVE, REOPEN }
        private final Path root = Path.of(System.getProperty("user.home"), "City project 東京");
        private final Path level = root.resolve("Main square.j3s");
        private final SnapSettings settings = new SnapSettings(true, .5f, 30, .25f);
        private EditorAreaComponent area;
        private Robot robot;
        private Step phase;

        @Override void prepareProject() throws Exception {
            area = getScene().findComponent(EditorAreaComponent.ID);
            robot = new Robot();
            if (Boolean.getBoolean("editor.create")) {
                Files.createDirectory(root);
                var scene = new SceneNode();
                scene.setName("Square");
                new BinaryExporter().save(scene, level.toFile());
                EditorConfig.getInstance().setCurrentAsset(root);
                var change = new ChangedCurrentAssetFolderEvent();
                change.setNewAssetFolder(root);
                FXEventManager.getInstance().notify(change);
                area.open(level);
                phase = Step.OPEN;
            } else {
                if (!root.equals(EditorConfig.getInstance().getCurrentAsset())) {
                    throw new AssertionError("Last project was lost");
                }
                phase = Step.REOPEN;
            }
            getScene().getWindow().requestFocus();
        }

        @Override String step() { return "workspace " + phase; }

        @Override boolean checkFrame() throws Exception {
            if (!(area.getCurrentEditor() instanceof SceneFileEditor editor) || getSceneProcessor().getReadbackCount() < 4) {
                return false;
            }
            if (!editor.getEditFile().equals(level)) throw new AssertionError("Wrong active document");
            var scale = (ToggleButton) editor.getPage().lookup("#tool-scale_tool");
            var model = editor.getCurrentModel();
            switch (phase) {
                case OPEN -> {
                    var add = (MenuButton) editor.getPage().lookup("#add-object");
                    add.getItems().stream().filter(item -> "Cube".equals(item.getText())).findFirst().orElseThrow().fire();
                    editor.setSnapping(settings);
                    editor.setLocalAxes(true);
                    if (!editor.isDirty() || model.getChild("Cube") == null) throw new AssertionError("Add cube");
                    click(scale);
                    phase = Step.TOOL;
                }
                case TOOL -> {
                    if (!scale.isSelected()) return false;
                    shortcut(KeyCode.D);
                    phase = Step.DUPLICATE;
                }
                case DUPLICATE -> {
                    if (model.getChild("Cube copy") == null) return false;
                    shortcut(KeyCode.S);
                    phase = Step.SAVE;
                }
                case SAVE, REOPEN -> {
                    if (editor.isDirty()) return false;
                    if (model.getQuantity() != 2 || model.getChild("Cube") == null || model.getChild("Cube copy") == null) {
                        throw new AssertionError("Scene contents did not survive a save");
                    }
                    if (!editor.snapping().equals(settings) || !editor.localAxes() || !scale.isSelected()) {
                        throw new AssertionError("Tool settings lost in " + phase + " " + editor.snapping());
                    }
                    if (phase == Step.REOPEN && getSceneProcessor().isUsingPbo()) throw new AssertionError("Expected sync");
                    screenshot(Path.of(System.getProperty("editor.screenshot")));
                    System.out.println("Verified " + phase + " with " + level.getFileName());
                    return true;
                }
            }
            return false;
        }

        private void click(Node node) {
            var box = node.localToScreen(node.getBoundsInLocal());
            robot.mouseMove(box.getCenterX(), box.getCenterY());
            robot.mouseClick(MouseButton.PRIMARY);
        }

        private void shortcut(KeyCode key) {
            var modifier = System.getProperty("os.name").startsWith("Mac") ? KeyCode.META : KeyCode.CONTROL;
            robot.keyPress(modifier);
            robot.keyType(key);
            robot.keyRelease(modifier);
        }
    }
}
