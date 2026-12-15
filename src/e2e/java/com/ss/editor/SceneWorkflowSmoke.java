package com.ss.editor;

import com.jme3.export.binary.BinaryImporter;
import com.jme3.math.Vector3f;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Node;
import com.ss.editor.control.transform.SnapSettings;
import com.ss.editor.control.transform.TransformBatch.Axis;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

final class SceneWorkflowSmoke {
    static void run(SceneFileEditor editor, Consumer<String> command) throws IOException {
        var model = editor.getCurrentModel();
        var cube = model.getChild("Cube");
        command.accept("Add floor");
        command.accept("Add cube");
        var block = editor.selectedObjects().getFirst();
        editor.transform(batch -> batch.translate(new Vector3f(2, 4, 0)));
        ExecutorManager.getInstance().onRenderThread(() -> {
            model.updateGeometricState();
            return null;
        });
        command.accept("Drop to floor");
        if (Math.abs(block.getWorldTranslation().y - .5f) > .001f) throw new AssertionError("Drop to floor");
        for (int i = 0; i < 4; i++) editor.undo();
        if (editor.isDirty() || model.getQuantity() != 1) throw new AssertionError("Undo blockout");
        editor.notifySelected(cube);
        command.accept("Duplicate selection");
        var copy = model.getChild("Cube copy");
        if (copy == null) throw new AssertionError("Duplicate did not attach");
        editor.selectFromViewport(cube, true);
        if (editor.selectedObjects().size() != 2) throw new AssertionError("Multi-selection failed");
        command.accept("Duplicate selection");
        if (model.getQuantity() != 4 || editor.selectedObjects().size() != 2) throw new AssertionError("Group copy");
        command.accept("Delete selection");
        if (model.getQuantity() != 2 || !editor.selectedObjects().isEmpty()) throw new AssertionError("Group delete");
        editor.undo();
        if (model.getQuantity() != 4 || editor.selectedObjects().size() != 2) throw new AssertionError("Restore group");
        editor.undo();
        editor.selectObjects(List.of(cube, copy));
        command.accept("Group selection");
        if (model.getQuantity() != 1 || !(model.getChild(0) instanceof Node group) || group.getQuantity() != 2) {
            throw new AssertionError("Group");
        }
        command.accept("Duplicate selection");
        var secondGroup = (Node) editor.selectedObjects().getFirst();
        var secondChild = secondGroup.getChild(1);
        // Revealing the first child shifts the row of everything under the second group.
        editor.selectObjects(List.of(secondChild, cube));
        if (!editor.selectedObjects().equals(List.of(cube, secondChild))) {
            throw new AssertionError("Selection across collapsed groups");
        }
        editor.selectRegion(List.of(cube, copy), false, true);
        if (!editor.selectedObjects().equals(List.of(copy, secondChild))) {
            throw new AssertionError("Toggle marquee");
        }
        editor.selectRegion(List.of(cube), true, false);
        if (!editor.selectedObjects().equals(List.of(cube, copy, secondChild))) {
            throw new AssertionError("Additive marquee");
        }
        editor.undo();
        editor.selectObjects(List.of(group));
        command.accept("Ungroup");
        if (editor.selectedObjects().size() != 2 || model.getChild(0) != cube) throw new AssertionError("Ungroup");
        editor.undo();
        editor.undo();
        if (editor.selectedObjects().size() != 2 || model.getChild(1) != copy) throw new AssertionError("Group undo");
        var height = (javafx.scene.control.TextField) editor.getPage().lookup("#multi-position-y");
        if (height == null || !height.isVisible()) throw new AssertionError("No group inspector");
        height.setText("NaN");
        height.fireEvent(new javafx.event.ActionEvent());
        if (!height.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid"))) {
            throw new AssertionError("Invalid inspector input");
        }
        height.setText("4.25");
        height.fireEvent(new javafx.event.ActionEvent());
        if (copy.getLocalTranslation().y != 4.25f || cube.getLocalTranslation().y != 4.25f) {
            throw new AssertionError("Inspector did not change both items");
        }
        editor.undo();
        command.accept("Toggle snapping");
        if (!editor.snapping().enabled()) throw new AssertionError("Snapping disabled");
        editor.transform(batch -> batch.transform(new Vector3f(2.2f, 0, 0), Axis.Y, 45, 2));
        command.accept("Align selection to grid");
        if (cube.getLocalTranslation().x != 2 || copy.getLocalTranslation().x != 2) throw new AssertionError("Align");
        editor.undo();
        editor.undo();
        ExecutorManager.getInstance().onRenderThread(() -> {
            if (!cube.getLocalTranslation().equals(Vector3f.ZERO) || copy.getLocalScale().x != 1) {
                throw new AssertionError("Undo lost the original poses");
            }
            return null;
        });
        editor.redo();
        editor.redo();
        editor.createPrefab("Pair");
        var instance = editor.selectedPrefab();
        if (instance == null || instance.getLocalTranslation().x != 2) throw new AssertionError("No linked pair");
        if (!editor.save()) throw new AssertionError("Could not save prefab link");
        var loader = new BinaryImporter();
        loader.setAssetManager(Editor.getInstance().getAssetManager());
        var saved = (Node) loader.load(editor.getEditFile().toFile());
        if (!(saved.getChild("Pair") instanceof AssetLinkNode link) || link.getChild("Cube copy") == null) {
            throw new AssertionError("Lost prefab after saving");
        }
        command.accept("Unpack prefab");
        if (model.getChild(0) instanceof AssetLinkNode) throw new AssertionError("Unpack");
        editor.undo();
        if (editor.isDirty()) throw new AssertionError("Undo did not reach save point");
        editor.insertPrefab(editor.getEditFile().getParent().resolve("Prefabs/Pair.j3o"));
        if (model.getQuantity() != 2) throw new AssertionError("Insert");
        editor.undo();
        editor.selectObjects(List.of(instance));
        command.accept("Refresh prefab instances");
        if (editor.selectedPrefab() != instance || editor.isDirty()) {
            throw new AssertionError("Refreshing a linked asset changed selection or dirty state");
        }
        editor.undo();
        editor.undo();
        editor.undo();
        editor.undo();
        if (model.getQuantity() != 1 || model.getChild(0) != cube) throw new AssertionError("Undo original hierarchy");
        editor.setSnapping(SnapSettings.DEFAULT);
        editor.selectObjects(List.of(cube));
        if (!editor.save()) throw new AssertionError("Could not restore scene");
        System.out.println("Verified multi-selection, grouped undo, snap, linked save, insert, refresh and unpack");
    }
}
