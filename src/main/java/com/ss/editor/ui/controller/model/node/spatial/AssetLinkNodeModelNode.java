package com.ss.editor.ui.controller.model.node.spatial;

import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Spatial;
import com.ss.editor.ui.Icons;
import com.ss.editor.ui.controller.tree.AbstractNodeTree;
import com.ss.editor.ui.controller.tree.node.ModelNode;
import java.util.List;
import javafx.scene.control.Menu;
import javafx.scene.image.Image;
import javafx.scene.input.Dragboard;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Only the wrapper and model keys are serialized by AssetLinkNode. Edit contents in the source. */
public class AssetLinkNodeModelNode extends NodeModelNode<AssetLinkNode> {
    public AssetLinkNodeModelNode(@NotNull AssetLinkNode element, long objectId) {
        super(element, objectId);
    }

    @Override protected List<Spatial> getSpatials() { return List.of(); }
    @Override protected Menu createCreationMenu(AbstractNodeTree<?> tree) { return null; }
    @Override protected Menu createToolMenu(AbstractNodeTree<?> tree) { return null; }
    @Override public boolean canAccept(ModelNode<?> child) { return false; }
    @Override public boolean canAcceptExternal(Dragboard board) { return false; }

    @Nullable
    @Override
    public Image getIcon() {
        return Icons.LINKED_NODE_16;
    }
}
