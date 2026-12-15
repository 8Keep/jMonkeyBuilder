package com.ss.editor.model.scene;

import com.jme3.material.MatParamOverride;
import com.jme3.math.Transform;
import com.jme3.math.Vector3f;
import com.jme3.scene.AssetLinkNode;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.shader.VarType;
import com.ss.editor.extension.scene.SceneLayer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class HierarchyInvariantsTest {
    @ParameterizedTest @ValueSource(longs = {31415, 16180, 27182, 12345})
    void reversibleEditsPreserveReferencesOrderAndLocalPoses(long seed) {
        var random = new Random(seed);
        var parent = new Node();
        var destination = new Node();
        destination.setLocalScale(-2, 1, .5f);
        destination.rotate(.4f, .7f, -.3f);
        for (int i = 0; i < 30; i++) {
            var item = new Node("part " + i);
            item.setLocalTranslation(random.nextFloat() * 100, i, random.nextFloat() * -20);
            item.rotate(random.nextFloat(), random.nextFloat(), random.nextFloat());
            parent.attachChild(item);
        }
        var original = List.copyOf(parent.getChildren());
        var poses = original.stream().map(item -> item.getLocalTransform().clone()).toList();
        for (int i = 0; i < 100; i++) {
            var selected = new ArrayList<>(original);
            Collections.shuffle(selected, random);
            var subset = selected.subList(0, 1 + random.nextInt(original.size()));
            var edit = switch (random.nextInt(4)) {
                case 0 -> HierarchyEdit.group(subset);
                case 1 -> HierarchyEdit.remove(subset);
                case 2 -> HierarchyEdit.duplicate(subset);
                default -> HierarchyEdit.reparent(subset, destination);
            };
            var first = edit.apply(true);
            var changed = List.copyOf(parent.getChildren());
            for (var item : subset) {
                int index = original.indexOf(item);
                Transform pose = poses.get(index);
                assertEquals(0, pose.getTranslation().distance(item.getWorldTranslation()), .0001f);
                assertEquals(0, pose.getScale().distance(item.getWorldScale()), .0001f);
            }
            edit.apply(false);
            assertEquals(original, parent.getChildren(), "undo " + i);
            assertEquals(first.selection(), edit.apply(true).selection(), "redo " + i);
            assertEquals(changed, parent.getChildren());
            edit.apply(false);
            assertEquals(0, destination.getQuantity());
            assertEquals(original, parent.getChildren());
            for (int j = 0; j < original.size(); j++) {
                assertSame(parent, original.get(j).getParent());
                assertEquals(poses.get(j), original.get(j).getLocalTransform());
            }
        }
    }

    @Test void aStaleEditNeverPartiallyChangesAnotherParent() {
        var a = new Node();
        var b = new Node();
        var one = new Node();
        var two = new Node();
        a.attachChild(one);
        b.attachChild(two);
        var edit = HierarchyEdit.remove(List.of(one, two));
        b.attachChildAt(new Node(), 0);
        assertThrows(IllegalStateException.class, () -> edit.apply(true));
        assertSame(a, one.getParent());
        assertSame(b, two.getParent());
    }

    @Test void cannotUngroupAwayAnAuthoredBatchPolicy() {
        var group = new Node();
        group.attachChild(new Node());
        new Node().attachChild(group);
        group.setBatchHint(Spatial.BatchHint.Never);
        assertFalse(HierarchyEdit.canUngroup(group));
    }

    @Test void unpackPreservesWrapperOverridesAndLayerWithoutSharingMutableState() {
        var link = new AssetLinkNode();
        var layer = new SceneLayer("Effects", false);
        SceneLayer.setLayer(layer, link);
        link.setBatchHint(Spatial.BatchHint.Never);
        link.addMatParamOverride(new MatParamOverride(VarType.Vector3, "Tint", new Vector3f(1, 2, 3)));
        link.attachChild(new Node("lamp"));
        var unlinked = Prefabs.unpack(link);
        assertSame(layer, SceneLayer.getLayer(unlinked));
        assertEquals(Spatial.BatchHint.Never, unlinked.getLocalBatchHint());
        assertEquals(1, unlinked.getLocalMatParamOverrides().size());
        var copy = unlinked.getLocalMatParamOverrides().get(0);
        var original = link.getLocalMatParamOverrides().get(0);
        assertNotSame(original, copy);
        assertEquals(original.getValue(), copy.getValue());
        ((Vector3f) copy.getValue()).zero();
        assertEquals(new Vector3f(1, 2, 3), original.getValue());
    }
}
