package com.ss.editor.play;

import com.jme3.app.LegacyApplication;
import com.jme3.bullet.BulletAppState.ThreadingType;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.SphereCollisionShape;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.renderer.RenderManager;
import com.jme3.system.NullRenderer;
import com.jme3.util.clone.Cloner;
import com.ss.editor.extension.scene.SceneNode;
import com.ss.editor.extension.scene.app.state.impl.bullet.EditableBulletSceneAppState;
import com.ss.editor.extension.scene.app.state.impl.bullet.debug.BulletDebugAppState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class EditableBulletSceneAppStateTest {
    private final RenderManager renderer = new RenderManager(new NullRenderer());

    @ParameterizedTest
    @EnumSource(ThreadingType.class)
    void aStoppedWorldIgnoresLateRenderCallsAndCanRestart(ThreadingType type) {
        var state = new EditableBulletSceneAppState();
        state.setThreadingType(type);
        state.setSpeed(1f);
        try {
            state.startPhysics();
            var first = state.getPhysicsSpace();
            assertNotNull(first);
            state.update(1f / 60);
            state.render(renderer);
            state.stopPhysics();
            state.stopPhysics();
            state.render(renderer);
            state.postRender();
            assertNull(state.getPhysicsSpace());
            assertNotSame(first, PhysicsSpace.getPhysicsSpace());
            state.startPhysics();
            assertNotSame(first, state.getPhysicsSpace());
        } finally {
            state.stopPhysics();
        }
    }

    @Test void cloningARunningSceneCopiesSettingsWithoutSharingItsWorldOrWorker() {
        var state = new EditableBulletSceneAppState();
        state.setThreadingType(ThreadingType.PARALLEL);
        state.setSpeed(2f);
        try {
            state.startPhysics();
            var copy = new Cloner().clone(state);
            assertNull(copy.getPhysicsSpace());
            assertEquals(2f, copy.getSpeed());
            assertEquals(ThreadingType.PARALLEL, copy.getThreadingType());
            assertNotSame(copy.getWorldMax(), state.getWorldMax());
        } finally {
            state.stopPhysics();
        }
    }

    @Test void changingThreadingAndDebugSettingsRebindsTheSceneAndDetachesOnCleanup() {
        var app = new LegacyApplication();
        var manager = app.getStateManager();
        var scene = new SceneNode();
        var body = new RigidBodyControl(new SphereCollisionShape(1f), 1f);
        scene.addControl(body);
        var state = new EditableBulletSceneAppState();
        state.setSceneNode(scene);
        state.setDebugEnabled(true);
        state.initialize(manager, app);
        try {
            assertNotNull(manager.getState(BulletDebugAppState.class));
            assertSame(state.getPhysicsSpace(), body.getPhysicsSpace());
            state.setThreadingType(ThreadingType.PARALLEL);
            var world = state.getPhysicsSpace();
            assertSame(world, body.getPhysicsSpace());
            state.setDebugEnabled(false);
            assertNull(manager.getState(BulletDebugAppState.class));
            assertSame(world, body.getPhysicsSpace(), "Toggling debug must preserve the simulation");
        } finally {
            state.cleanup();
        }
        assertNull(body.getPhysicsSpace());
        assertNull(state.getPhysicsSpace());
    }
}
