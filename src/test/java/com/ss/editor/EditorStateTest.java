package com.ss.editor;

import com.jme3.animation.AnimControl;
import com.jme3.animation.Animation;
import com.jme3.export.binary.BinaryImporter;
import com.ss.editor.util.AnimationUtils;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.texture.Image;
import com.ss.editor.executor.impl.GLTaskExecutor;
import com.ss.editor.util.LayerVisibility;
import com.ss.editor.util.LocalObjects;
import com.ss.editor.util.TextureEdits;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;

import static org.junit.jupiter.api.Assertions.*;

class EditorStateTest {
    @Test
    void renameKeepsAnimationIdentityAndRejectsCollisions() {
        var control = new AnimControl();
        var walk = new Animation("Walk", 1);
        control.addAnim(walk);
        control.addAnim(new Animation("Run", 2));
        assertThrows(IllegalArgumentException.class, () -> AnimationUtils.changeName(control, walk, "Walk", "Run"));
        AnimationUtils.changeName(control, walk, "Walk", "Stroll");
        assertNull(control.getAnim("Walk"));
        assertSame(walk, control.getAnim("Stroll"));
        assertEquals("Stroll", walk.getName());
    }

    @Test
    void hiddenLayersDoNotChangeSavedCullHints() throws IOException {
        Node root = new Node();
        Node child = new Node("child");
        root.attachChild(child);
        child.setCullHint(CullHint.Never);
        LayerVisibility.setVisible(child, false);
        LayerVisibility.setVisible(child, false);
        var bytes = new ByteArrayOutputStream();
        LayerVisibility.export(root, bytes);
        Node restored = (Node) new BinaryImporter().load(bytes.toByteArray());
        assertEquals(CullHint.Never, restored.getChild("child").getLocalCullHint());
        assertEquals(CullHint.Always, child.getLocalCullHint());
        LayerVisibility.setVisible(child, true);
        assertEquals(CullHint.Never, child.getLocalCullHint());
    }

    @Test
    void failedSaveKeepsHiddenLayerHidden() {
        Node node = new Node();
        LayerVisibility.setVisible(node, false);
        assertThrows(IOException.class, () -> LayerVisibility.export(node, new OutputStream() {
            @Override public void write(int value) throws IOException {
                throw new IOException("Full disk");
            }
        }));
        assertFalse(LayerVisibility.isVisible(node));
        assertEquals(CullHint.Always, node.getLocalCullHint());
    }

    @Test
    void paintHistoryTracksImageIdentityAndSavePoint() {
        Image first = new Image();
        Image second = new Image();
        var stroke = TextureEdits.stroke(first);
        stroke.applied(true);
        assertTrue(TextureEdits.isDirty(first));
        assertFalse(TextureEdits.isDirty(second));
        stroke.applied(false);
        assertFalse(TextureEdits.isDirty(first));
        stroke.applied(true);
        TextureEdits.saved(first);
        assertFalse(TextureEdits.isDirty(first));
        stroke.applied(false);
        assertTrue(TextureEdits.isDirty(first));
        stroke.applied(true);
        assertFalse(TextureEdits.isDirty(first));
    }

    @Test
    void paintingAfterUndoOfASavedStrokeCreatesANewDirtyRevision() {
        Image map = new Image();
        var original = TextureEdits.stroke(map);
        original.applied(true);
        TextureEdits.saved(map);
        original.applied(false);
        TextureEdits.stroke(map).applied(true);
        assertTrue(TextureEdits.isDirty(map), "The texture would be skipped during save");
    }

    @Test
    void jobsQueuedDuringDispatchWaitForTheNextFrame() {
        var queue = GLTaskExecutor.getInstance();
        var seen = new ArrayList<Integer>();
        queue.addToExecute(() -> {
            seen.add(1);
            queue.addToExecute(() -> seen.add(3));
        });
        queue.addToExecute(() -> seen.add(2));
        queue.dispatch();
        assertEquals(List.of(1, 2), seen);
        queue.dispatch();
        assertEquals(List.of(1, 2, 3), seen);
    }

    @Test
    void scratchObjectsAreLocalToTheCallingThread() throws Exception {
        var other = new FutureTask<>(LocalObjects::get);
        Thread.startVirtualThread(other);
        assertSame(LocalObjects.get(), LocalObjects.get());
        assertNotSame(LocalObjects.get(), other.get());
    }
}
