package com.ss.editor.ui.controller.model.tree;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.ss.editor.model.undo.editor.ModelChangeConsumer;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import com.ss.editor.ui.controller.model.tree.action.operation.MoveChildOperation;
import com.ss.editor.ui.controller.tree.AbstractNodeTreeCell;
import com.ss.editor.ui.controller.tree.node.ModelNode;
import javafx.scene.control.TreeItem;
import org.jetbrains.annotations.NotNull;

import static com.ss.rlib.util.ObjectUtils.notNull;

/**
 * THe implementation of {@link AbstractNodeTreeCell} to show model nodes.
 *
 * @author JavaSaBr
 */
public class ModelNodeTreeCell extends AbstractNodeTreeCell<ModelChangeConsumer, ModelNodeTree> {

    /**
     * Instantiates a new Model node tree cell.
     *
     * @param nodeTree the node tree
     */
    ModelNodeTreeCell(@NotNull final ModelNodeTree nodeTree) {
        super(nodeTree);
    }

    @Override
    protected boolean processDragDropped(@NotNull final TreeItem<ModelNode<?>> dragTreeItem, @NotNull final ModelNode<?> dragItem,
                                         @NotNull final ModelNode<?> item, final boolean isCopy,
                                         @NotNull final TreeItem<ModelNode<?>> newParentItem, @NotNull final Object element) {

        if (element instanceof Spatial) {

            final ModelNodeTree nodeTree = getNodeTree();
            final ModelChangeConsumer changeConsumer = notNull(nodeTree.getChangeConsumer());

            final TreeItem<ModelNode<?>> parent = dragTreeItem.getParent();

            final ModelNode<?> prevParent = parent.getValue();
            final ModelNode<?> newParent = newParentItem.getValue();
            if (newParent == prevParent) return true;

            final Spatial spatial = (Spatial) element;
            final Node prevParentNode = (Node) prevParent.getElement();
            final Node newParentNode = (Node) newParent.getElement();
            if (changeConsumer instanceof AbstractSceneFileEditor<?, ?, ?, ?> scene) {
                scene.reparent(spatial, newParentNode);
                return false;
            }
            final int childIndex = prevParentNode.getChildIndex(spatial);

            changeConsumer.execute(new MoveChildOperation(spatial, prevParentNode, newParentNode, childIndex));
            return false;
        }

        return super.processDragDropped(dragTreeItem, dragItem, item, isCopy, newParentItem, element);
    }
}
