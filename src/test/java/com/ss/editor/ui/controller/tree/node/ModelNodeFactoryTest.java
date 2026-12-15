package com.ss.editor.ui.controller.tree.node;

import com.jme3.bullet.collision.shapes.BoxCollisionShape;
import com.jme3.light.SpotLight;
import com.jme3.math.Vector3f;
import com.jme3.scene.AssetLinkNode;
import com.ss.editor.ui.controller.model.node.light.SpotLightModelNode;
import com.ss.editor.ui.controller.model.node.physics.shape.BoxCollisionShapeModelNode;
import com.ss.editor.ui.controller.model.node.spatial.AssetLinkNodeModelNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelNodeFactoryTest {
    @Test void selectsTheSpecificNodeAndKeepsElementIdentity() {
        var linked = new AssetLinkNode();
        var node = assertInstanceOf(AssetLinkNodeModelNode.class, ModelNodeFactory.createFor(linked));
        assertSame(linked, node.getElement());
        assertInstanceOf(SpotLightModelNode.class, ModelNodeFactory.createFor(new SpotLight()));
        assertInstanceOf(BoxCollisionShapeModelNode.class,
                ModelNodeFactory.createFor(new BoxCollisionShape(new Vector3f(1, 2, 3))));
        assertNull(ModelNodeFactory.createFor(null));
        assertNull(ModelNodeFactory.createFor(new Object()));
    }

    @Test void waypointsHaveIndividualNamesAndIdsEvenAtTheSamePosition() {
        var position = new Vector3f(1, 2, 3);
        var first = ModelNodeFactory.createPosition(position);
        var second = ModelNodeFactory.createPosition(position);
        first.setName("First");
        second.setName("Second");
        assertNotEquals(first.getObjectId(), second.getObjectId());
        assertEquals("First", first.getName());
        assertSame(position, second.getElement());
    }
}
