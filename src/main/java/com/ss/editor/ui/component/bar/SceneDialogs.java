package com.ss.editor.ui.component.bar;

import com.jme3.math.Vector3f;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.control.transform.SnapSettings;
import com.ss.editor.control.transform.TransformBatch.Axis;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import java.nio.file.Path;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

/** Modal input stays on FX. Only validated values are passed to a scene command. */
final class SceneDialogs {
    private SceneDialogs() {}

    private static Dialog<ButtonType> form(AbstractSceneFileEditor<?, ?, ?, ?> editor, String title, GridPane grid) {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(editor.getPage().getScene().getWindow());
        dialog.setTitle(title);
        grid.setPadding(new Insets(14));
        grid.setHgap(16);
        grid.setVgap(12);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.APPLY, ButtonType.CANCEL);
        return dialog;
    }

    static void snapping(AbstractSceneFileEditor<?, ?, ?, ?> editor) {
        var settings = editor.snapping();
        var grid = new GridPane();
        var enabled = new CheckBox("Snap while dragging");
        enabled.setSelected(settings.enabled());
        grid.add(enabled, 0, 0, 2, 1);
        var distance = field(grid, 1, "Move in world units", settings.move());
        var angle = field(grid, 2, "Rotate in degrees", settings.degrees());
        var scale = field(grid, 3, "Scale increment", settings.scale());
        var dialog = form(editor, "Snap increments", grid);
        dialog.getDialogPane().lookupButton(ButtonType.APPLY).disableProperty().bind(
                Bindings.createBooleanBinding(() -> !(value(distance) > 0 && value(angle) > 0 && value(scale) > 0),
                        distance.textProperty(), angle.textProperty(), scale.textProperty()));
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.APPLY) {
            editor.setSnapping(new SnapSettings(enabled.isSelected(), value(distance), value(angle), value(scale)));
        }
    }

    static void transform(AbstractSceneFileEditor<?, ?, ?, ?> editor) {
        var grid = new GridPane();
        var x = field(grid, 0, "Move X", 0);
        var y = field(grid, 1, "Move Y", 0);
        var z = field(grid, 2, "Move Z", 0);
        var axis = new ChoiceBox<Axis>();
        axis.getItems().setAll(Axis.values());
        axis.setValue(Axis.Y);
        grid.addRow(3, new Label("Rotation axis"), axis);
        var degrees = field(grid, 4, "Angle in degrees", 0);
        var scale = field(grid, 5, "Uniform scale factor", 1);
        var dialog = form(editor, "Transform selection in world space", grid);
        dialog.getDialogPane().lookupButton(ButtonType.APPLY).disableProperty().bind(
                Bindings.createBooleanBinding(() -> !(value(scale) > 0) || !Float.isFinite(value(degrees))
                        || !Float.isFinite(value(x)) || !Float.isFinite(value(y)) || !Float.isFinite(value(z)),
                        x.textProperty(), y.textProperty(), z.textProperty(), degrees.textProperty(), scale.textProperty()));
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.APPLY) {
            var delta = new Vector3f(value(x), value(y), value(z));
            var rotation = axis.getValue();
            float angle = value(degrees);
            float factor = value(scale);
            editor.transform(batch -> batch.transform(delta, rotation, angle, factor));
        }
    }

    private static TextField field(GridPane grid, int row, String name, float initial) {
        var input = new TextField(Float.toString(initial));
        var label = new Label(name);
        label.setLabelFor(input);
        grid.addRow(row, label, input);
        return input;
    }

    private static float value(TextField field) {
        try {
            float value = Float.parseFloat(field.getText().strip());
            return Float.isFinite(value) ? value : Float.NaN;
        } catch (NumberFormatException ignored) {
            return Float.NaN;
        }
    }

    static void createPrefab(SceneFileEditor editor) {
        var dialog = new TextInputDialog("New prefab");
        dialog.initOwner(editor.getPage().getScene().getWindow());
        dialog.setTitle("Create linked prefab");
        dialog.setHeaderText("Save to Prefabs and replace the selection with a linked instance");
        dialog.setContentText("Model name");
        dialog.showAndWait().ifPresent(editor::createPrefab);
    }

    static void insertPrefab(SceneFileEditor editor) {
        var picker = new FileChooser();
        picker.setTitle("Insert a linked model at the camera target");
        Path root = EditorConfig.getInstance().getCurrentAsset();
        var folder = root.resolve("Prefabs").toFile();
        picker.setInitialDirectory(folder.isDirectory() ? folder : root.toFile());
        picker.getExtensionFilters().add(new FileChooser.ExtensionFilter("jME model", "*.j3o"));
        var file = picker.showOpenDialog(editor.getPage().getScene().getWindow());
        if (file != null) editor.insertPrefab(file.toPath());
    }
}
