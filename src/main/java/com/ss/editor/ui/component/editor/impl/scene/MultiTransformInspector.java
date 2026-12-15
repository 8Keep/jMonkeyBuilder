package com.ss.editor.ui.component.editor.impl.scene;

import com.jme3.scene.Spatial;
import com.ss.editor.control.transform.TransformBatch;
import com.ss.editor.control.transform.TransformBatch.Axis;
import com.ss.editor.control.transform.TransformField;
import com.ss.editor.manager.ExecutorManager;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** One field edits just one axis for all selected roots, including a mixed selection. */
final class MultiTransformInspector extends ScrollPane {
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    private final AbstractSceneFileEditor<?, ?, ?, ?> editor;
    private final EnumMap<TransformField, TextField[]> fields = new EnumMap<>(TransformField.class);
    private final Label title = new Label();
    private int revision;

    MultiTransformInspector(AbstractSceneFileEditor<?, ?, ?, ?> editor) {
        this.editor = editor;
        setId("multi-transform");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setMinHeight(0);
        title.getStyleClass().add("inspector-title");
        var reset = new Button("Reset transforms");
        reset.getStyleClass().add("inspector-action");
        reset.setOnAction(event -> editor.transform(TransformBatch::reset));
        var hint = new Label("—  Mixed values. Enter to apply.");
        hint.setWrapText(true);
        hint.getStyleClass().add("inspector-hint");
        var body = new VBox(6, title, row(TransformField.POSITION, "Local position"),
                row(TransformField.ROTATION, "Rotation (°)"), row(TransformField.SCALE, "Scale"), hint, reset);
        body.getStyleClass().add("transform-fields");
        setContent(body);
        managedProperty().bind(visibleProperty());
        setVisible(false);
    }

    private VBox row(TransformField field, String caption) {
        var inputs = new TextField[3];
        fields.put(field, inputs);
        var row = new HBox(4);
        for (Axis axis : Axis.values()) {
            var input = new TextField();
            input.setPromptText("—");
            input.setId(("multi-" + field + "-" + axis).toLowerCase(Locale.ROOT));
            input.setAccessibleText(caption + " " + axis);
            input.setTooltip(new Tooltip("Enter to set " + caption.toLowerCase(Locale.ROOT) +
                    " " + axis + " for all selected objects. Esc cancels."));
            input.setMinWidth(0);
            input.setPrefColumnCount(4);
            input.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(input, Priority.ALWAYS);
            input.setOnAction(event -> commit(field, axis, input));
            input.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ESCAPE) {
                    restore(input);
                    event.consume();
                }
            });
            input.focusedProperty().addListener((property, before, focused) -> {
                if (!focused) restore(input);
            });
            inputs[axis.ordinal()] = input;
            var label = new Label(axis.name());
            label.setLabelFor(input);
            label.getStyleClass().add("axis-" + axis);
            row.getChildren().addAll(label, input);
        }
        row.getStyleClass().add("transform-row");
        return new VBox(2, new Label(caption), row);
    }

    private void commit(TransformField field, Axis axis, TextField input) {
        try {
            float value = Float.parseFloat(input.getText().strip());
            if (!Float.isFinite(value)) throw new NumberFormatException();
            if (!input.getText().equals(input.getUserData())) {
                editor.transform(batch -> batch.setLocal(field, axis, value));
            }
            input.pseudoClassStateChanged(INVALID, false);
            input.selectAll();
            refresh();
        } catch (NumberFormatException invalid) {
            input.pseudoClassStateChanged(INVALID, true);
            input.selectAll();
        }
    }

    private void restore(TextField input) {
        input.setText((String) input.getUserData());
        input.pseudoClassStateChanged(INVALID, false);
    }

    void refresh() {
        int request = ++revision;
        List<Spatial> selected = editor.selectedObjects();
        setVisible(selected.size() > 1);
        if (!isVisible()) return;
        title.setText("Transform   ·   " + selected.size() + " objects");
        var tasks = ExecutorManager.getInstance();
        tasks.addEditorThreadTask(() -> {
            var result = new EnumMap<TransformField, TransformField.Values>(TransformField.class);
            for (var field : TransformField.values()) result.put(field, field.common(selected));
            tasks.addFXTask(() -> {
                if (request != revision) return;
                result.forEach((field, values) -> {
                    for (var axis : Axis.values()) {
                        float value = values.get(axis);
                        var input = fields.get(field)[axis.ordinal()];
                        input.setUserData(Float.isFinite(value) ? Float.toString(value) : "");
                        restore(input);
                    }
                });
            });
        });
    }
}
