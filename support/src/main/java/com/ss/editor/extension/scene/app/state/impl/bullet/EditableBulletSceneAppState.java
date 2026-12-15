package com.ss.editor.extension.scene.app.state.impl.bullet;

import com.jme3.app.Application;
import com.jme3.app.state.AbstractAppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.bullet.BulletAppState.ThreadingType;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.PhysicsSpace.BroadphaseType;
import com.jme3.bullet.PhysicsTickListener;
import com.jme3.bullet.control.PhysicsControl;
import com.jme3.export.InputCapsule;
import com.jme3.export.JmeExporter;
import com.jme3.export.JmeImporter;
import com.jme3.export.OutputCapsule;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.Control;
import com.jme3.util.clone.Cloner;
import com.ss.editor.extension.property.EditablePropertyType;
import com.ss.editor.extension.scene.app.state.EditableSceneAppState;
import com.ss.editor.extension.property.EditableProperty;
import com.ss.editor.extension.property.SimpleProperty;
import com.ss.editor.extension.scene.SceneNode;
import com.ss.editor.extension.scene.app.state.impl.bullet.debug.BulletDebugAppState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.ss.rlib.logging.Logger;
import com.ss.rlib.logging.LoggerManager;
import com.ss.rlib.util.array.Array;
import com.ss.rlib.util.array.ArrayFactory;

import java.io.IOException;
import java.util.concurrent.*;

/**
 * The implementation of an editable bullet state.
 *
 * @author JavaSaBr
 */
public class EditableBulletSceneAppState extends AbstractAppState implements EditableSceneAppState,
        PhysicsTickListener {

    /**
     * The constant LOGGER.
     */
    protected static final Logger LOGGER = LoggerManager.getLogger(EditableBulletSceneAppState.class);

    /**
     * The physics space.
     */
    @Nullable
    protected volatile PhysicsSpace physicsSpace;

    /**
     * The time per frame.
     */
    protected volatile float tpf;

    /**
     * The executor.
     */
    @Nullable
    private ExecutorService executor;

    /**
     * The state manager.
     */
    @Nullable
    protected AppStateManager stateManager;

    /**
     * The debug state.
     */
    @Nullable
    protected BulletDebugAppState debugAppState;

    /**
     * The scene node.
     */
    @Nullable
    protected SceneNode sceneNode;

    /**
     * The threading type.
     */
    @NotNull
    protected ThreadingType threadingType;

    /**
     * The broadphase type.
     */
    @NotNull
    protected BroadphaseType broadphaseType;

    /**
     * The world min.
     */
    @NotNull
    protected Vector3f worldMin;

    /**
     * Thw world max.
     */
    @NotNull
    protected Vector3f worldMax;

    /**
     * The reference to background physics updating.
     */
    @Nullable
    private CompletableFuture<Void> physicsFuture;

    /**
     * The speed.
     */
    protected volatile float speed;

    /**
     * The flag to enable debug.
     */
    protected volatile boolean debugEnabled;

    /**
     * Instantiates a new Editable bullet scene app state.
     */
    public EditableBulletSceneAppState() {
        this.threadingType = ThreadingType.SEQUENTIAL;
        this.broadphaseType = BroadphaseType.DBVT;
        this.worldMin = new Vector3f(-10000f, -10000f, -10000f);
        this.worldMax = new Vector3f(10000f, 10000f, 10000f);
        this.debugEnabled = false;
    }

    @Override
    public void setSceneNode(@Nullable final SceneNode sceneNode) {
        this.sceneNode = sceneNode;
    }

    /**
     * Gets scene node.
     *
     * @return the scene node.
     */
    @Nullable
    protected SceneNode getSceneNode() {
        return sceneNode;
    }

    /**
     * Sets debug enabled.
     *
     * @param debugEnabled the flag to enable debug.
     */
    public void setDebugEnabled(final boolean debugEnabled) {
        this.debugEnabled = debugEnabled;
        refreshDebugState();
    }

    /**
     * Is debug enabled boolean.
     *
     * @return true if debug is enabled.
     */
    public boolean isDebugEnabled() {
        return debugEnabled;
    }

    /**
     * Gets physics space.
     *
     * @return the physics space.
     */
    @Nullable
    public PhysicsSpace getPhysicsSpace() {
        return physicsSpace;
    }

    /**
     * Gets speed.
     *
     * @return the speed.
     */
    public float getSpeed() {
        return speed;
    }

    /**
     * Sets speed.
     *
     * @param speed the speed.
     */
    public void setSpeed(final float speed) {
        this.speed = speed;
    }

    /**
     * Gets tpf.
     *
     * @return the time per frame.
     */
    public float getTpf() {
        return tpf;
    }

    @NotNull
    @Override
    public String getName() {
        return "Bullet state";
    }

    /**
     * Sets threading type.
     *
     * @param threadingType the threading type
     */
    public void setThreadingType(@NotNull final ThreadingType threadingType) {
        if (this.threadingType == threadingType) return;
        this.threadingType = threadingType;
        rebuildState();
    }

    /**
     * Gets threading type.
     *
     * @return the threading type
     */
    @NotNull
    public ThreadingType getThreadingType() {
        return threadingType;
    }

    /**
     * Sets broadphase type.
     *
     * @param broadphaseType the broadphase type
     */
    public void setBroadphaseType(@NotNull final BroadphaseType broadphaseType) {
        this.broadphaseType = broadphaseType;
        rebuildState();
    }

    /**
     * Gets broadphase type.
     *
     * @return the broadphase type
     */
    @NotNull
    public BroadphaseType getBroadphaseType() {
        return broadphaseType;
    }

    /**
     * Gets world max.
     *
     * @return the world max
     */
    @NotNull
    public Vector3f getWorldMax() {
        return worldMax;
    }

    /**
     * Sets world max.
     *
     * @param worldMax the world max
     */
    public void setWorldMax(@NotNull final Vector3f worldMax) {
        this.worldMax.set(worldMax);
        rebuildState();
    }

    /**
     * Gets world min.
     *
     * @return the world min
     */
    @NotNull
    public Vector3f getWorldMin() {
        return worldMin;
    }

    /**
     * Sets world min.
     *
     * @param worldMin the world min
     */
    public void setWorldMin(@NotNull final Vector3f worldMin) {
        this.worldMin.set(worldMin);
        rebuildState();
    }

    @Override
    public void initialize(@NotNull final AppStateManager stateManager, @NotNull final Application app) {
        super.initialize(stateManager, app);
        this.stateManager = stateManager;
        startPhysics();
    }

    private void refreshDebugState() {
        final var manager = stateManager;
        final var space = physicsSpace;
        final var debug = debugAppState;
        if (manager == null) return;
        if (debugEnabled && space != null) {
            if (debug == null) {
                final var overlay = new BulletDebugAppState(space);
                manager.attach(overlay);
                debugAppState = overlay;
            }
        } else if (debug != null) {
            manager.detach(debug);
            debugAppState = null;
        }
    }

    private void updateNode(@NotNull final Spatial spatial, @Nullable final PhysicsSpace physicsSpace) {
        spatial.depthFirstTraversal(sp -> {

            final int numControls = sp.getNumControls();

            for (int i = 0; i < numControls; i++) {
                final Control control = sp.getControl(i);
                if (control instanceof PhysicsControl) {
                    ((PhysicsControl) control).setPhysicsSpace(physicsSpace);
                }
            }
        });
    }

    @Override
    public void cleanup() {
        stopPhysics();
        stateManager = null;
        super.cleanup();
    }

    /** Lifecycle and frame callbacks run on the application thread. */
    public void startPhysics() {
        if (physicsSpace == null) {
            final PhysicsSpace space;
            if (threadingType == ThreadingType.PARALLEL) {
                final var worker = Executors.newSingleThreadExecutor();
                try {
                    // jBullet initializes thread-local state on its simulation thread.
                    space = CompletableFuture.supplyAsync(this::createSpace, worker).join();
                } catch (RuntimeException | Error failure) {
                    worker.shutdown();
                    throw failure;
                }
                executor = worker;
                PhysicsSpace.setLocalThreadPhysicsSpace(space);
            } else {
                space = createSpace();
            }
            space.addTickListener(this);
            physicsSpace = space;
        }
        refreshDebugState();
        final var scene = getSceneNode();
        if (scene != null) updateNode(scene, physicsSpace);
    }

    private PhysicsSpace createSpace() {
        return new PhysicsSpace(worldMin, worldMax, broadphaseType);
    }

    protected void rebuildState() {
        if (physicsSpace == null) return;
        stopPhysics();
        startPhysics();
    }

    public void stopPhysics() {
        final var space = physicsSpace;
        if (space == null) return;

        // A late postRender must never race control removal or world destruction.
        finishStep();
        physicsSpace = null;
        refreshDebugState();
        final var scene = getSceneNode();
        if (scene != null) updateNode(scene, null);

        final var worker = executor;
        if (worker != null) {
            worker.shutdown();
            executor = null;
        }
        if (PhysicsSpace.getPhysicsSpace() == space) {
            PhysicsSpace.setLocalThreadPhysicsSpace(null);
        }
        space.removeTickListener(this);
        space.destroy();
    }

    @Override
    public void render(@NotNull final RenderManager renderManager) {
        final var space = physicsSpace;
        if (!isEnabled() || space == null) return;
        final float step = tpf * speed;
        final var worker = executor;
        if (worker == null) {
            space.update(step);
        } else {
            finishStep();
            physicsFuture = CompletableFuture.runAsync(() -> space.update(step), worker);
        }
    }

    @Override
    public void postRender() {
        finishStep();
    }

    private void finishStep() {
        final var future = physicsFuture;
        if (future == null) return;
        try {
            future.join();
        } catch (CompletionException failure) {
            LOGGER.warning(failure);
        } finally {
            physicsFuture = null;
        }
    }

    @Override
    public void prePhysicsTick(@NotNull final PhysicsSpace space, final float tpf) {

    }

    @Override
    public void physicsTick(@NotNull final PhysicsSpace space, final float tpf) {

    }

    @Override
    public void update(final float tpf) {
        super.update(tpf);

        final PhysicsSpace physicsSpace = getPhysicsSpace();
        if (physicsSpace != null) {
            physicsSpace.distributeEvents();
        }

        this.tpf = tpf;
    }

    @Override
    public void notifyAdded(@NotNull final Object object) {
        if (object instanceof PhysicsControl) {
            ((PhysicsControl) object).setPhysicsSpace(getPhysicsSpace());
        } else if (object instanceof Spatial) {
            updateNode((Spatial) object, getPhysicsSpace());
        }
    }

    @Override
    public void notifyRemoved(@NotNull final Object object) {
        if (object instanceof PhysicsControl) {
            ((PhysicsControl) object).setPhysicsSpace(null);
        } else if (object instanceof Spatial) {
            updateNode((Spatial) object, null);
        }
    }

    @NotNull
    @Override
    public Array<EditableProperty<?, ?>> getEditableProperties() {

        final Array<EditableProperty<?, ?>> result = ArrayFactory.newArray(EditableProperty.class);

        result.add(new SimpleProperty<>(EditablePropertyType.BOOLEAN, "Debug enabled", this,
                                        EditableBulletSceneAppState::isDebugEnabled,
                                        EditableBulletSceneAppState::setDebugEnabled));
        result.add(new SimpleProperty<>(EditablePropertyType.FLOAT, "Speed", this,
                                        EditableBulletSceneAppState::getSpeed,
                                        EditableBulletSceneAppState::setSpeed));
        result.add(new SimpleProperty<>(EditablePropertyType.ENUM, "Broadphase type", this,
                                        EditableBulletSceneAppState::getBroadphaseType,
                                        EditableBulletSceneAppState::setBroadphaseType));
        result.add(new SimpleProperty<>(EditablePropertyType.ENUM, "Threading type", this,
                                        EditableBulletSceneAppState::getThreadingType,
                                        EditableBulletSceneAppState::setThreadingType));
        result.add(new SimpleProperty<>(EditablePropertyType.VECTOR_3F, "World max", this,
                                        EditableBulletSceneAppState::getWorldMax,
                                        EditableBulletSceneAppState::setWorldMax));
        result.add(new SimpleProperty<>(EditablePropertyType.VECTOR_3F, "World min", this,
                                        EditableBulletSceneAppState::getWorldMin,
                                        EditableBulletSceneAppState::setWorldMin));

        return result;
    }

    @Override
    public Object jmeClone() {
        try {
            return super.clone();
        } catch (final CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void cloneFields(@NotNull final Cloner cloner, @NotNull final Object original) {
        // A snapshot owns its configuration. Runtime objects belong to the original scene.
        initialized = false;
        physicsSpace = null;
        executor = null;
        physicsFuture = null;
        stateManager = null;
        debugAppState = null;
        tpf = 0;
        sceneNode = cloner.clone(sceneNode);
        worldMin = cloner.clone(worldMin);
        worldMax = cloner.clone(worldMax);
    }

    @Override
    public void write(@NotNull final JmeExporter exporter) throws IOException {
        final OutputCapsule capsule = exporter.getCapsule(this);
        capsule.write(sceneNode, "sceneNode", null);
        capsule.write(threadingType, "threadingType", ThreadingType.SEQUENTIAL);
        capsule.write(broadphaseType, "broadphaseType", BroadphaseType.DBVT);
        capsule.write(worldMin, "worldMin", null);
        capsule.write(worldMax, "worldMax", null);
        capsule.write(speed, "speed", 0);
        capsule.write(debugEnabled, "debugEnabled", false);
    }

    @Override
    public void read(@NotNull final JmeImporter importer) throws IOException {
        final InputCapsule capsule = importer.getCapsule(this);
        sceneNode = (SceneNode) capsule.readSavable("sceneNode", null);
        threadingType = capsule.readEnum("threadingType", ThreadingType.class, ThreadingType.SEQUENTIAL);
        broadphaseType = capsule.readEnum("broadphaseType", BroadphaseType.class, BroadphaseType.DBVT);
        worldMin = (Vector3f) capsule.readSavable("worldMin", worldMin);
        worldMax = (Vector3f) capsule.readSavable("worldMax", worldMax);
        speed = capsule.readFloat("speed", 0);
        debugEnabled = capsule.readBoolean("debugEnabled", false);
    }
}
