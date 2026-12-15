package com.ss.editor.ui.controller.tree.node;

import com.jme3.animation.*;
import com.jme3.audio.AudioNode;
import com.jme3.bullet.collision.shapes.*;
import com.jme3.bullet.collision.shapes.infos.ChildCollisionShape;
import com.jme3.bullet.control.CharacterControl;
import com.jme3.bullet.control.KinematicRagdollControl;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.bullet.control.VehicleControl;
import com.jme3.bullet.objects.VehicleWheel;
import com.jme3.cinematic.MotionPath;
import com.jme3.cinematic.events.MotionEvent;
import com.jme3.effect.ParticleEmitter;
import com.jme3.effect.influencers.DefaultParticleInfluencer;
import com.jme3.effect.influencers.EmptyParticleInfluencer;
import com.jme3.effect.influencers.RadialParticleInfluencer;
import com.jme3.effect.shapes.*;
import com.jme3.light.*;
import com.jme3.math.Vector3f;
import com.jme3.scene.*;
import com.jme3.scene.control.Control;
import com.jme3.terrain.geomipmap.TerrainGrid;
import com.jme3.terrain.geomipmap.TerrainQuad;
import com.ss.editor.extension.scene.SceneLayer;
import com.ss.editor.extension.scene.SceneNode;
import com.ss.editor.model.node.Toneg0dParticleInfluencers;
import com.ss.editor.ui.controller.layer.LayersRoot;
import com.ss.editor.ui.controller.layer.node.LayersRootModelNode;
import com.ss.editor.ui.controller.layer.node.SceneLayerModelNode;
import com.ss.editor.ui.controller.model.node.BufferModelNode;
import com.ss.editor.ui.controller.model.node.PositionModelNode;
import com.ss.editor.ui.controller.model.node.VertexBufferModelNode;
import com.ss.editor.ui.controller.model.node.control.ControlModelNode;
import com.ss.editor.ui.controller.model.node.control.SkeletonControlModelNode;
import com.ss.editor.ui.controller.model.node.control.anim.*;
import com.ss.editor.ui.controller.model.node.control.motion.MotionEventModelNode;
import com.ss.editor.ui.controller.model.node.control.motion.MotionPathModelNode;
import com.ss.editor.ui.controller.model.node.control.physics.CharacterControlModelNode;
import com.ss.editor.ui.controller.model.node.control.physics.RagdollControlModelNode;
import com.ss.editor.ui.controller.model.node.control.physics.RigidBodyControlModelNode;
import com.ss.editor.ui.controller.model.node.control.physics.vehicle.VehicleControlModelNode;
import com.ss.editor.ui.controller.model.node.control.physics.vehicle.VehicleWheelModelNode;
import com.ss.editor.ui.controller.model.node.light.*;
import com.ss.editor.ui.controller.model.node.physics.shape.*;
import com.ss.editor.ui.controller.model.node.spatial.*;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.ParticleEmitterModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.influencer.DefaultParticleInfluencerModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.influencer.EmptyParticleInfluencerModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.influencer.ParticleInfluencerModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.influencer.RadialParticleInfluencerModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.shape.*;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.toneg0d.Toneg0dParticleEmitterNodeModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.toneg0d.influencer.Toneg0dParticleInfluencerModelNode;
import com.ss.editor.ui.controller.model.node.spatial.particle.emitter.toneg0d.influencer.Toneg0dParticleInfluencersModelNode;
import com.ss.editor.ui.controller.model.node.spatial.scene.SceneNodeModelNode;
import com.ss.editor.ui.controller.model.node.spatial.terrain.TerrainGridModelNode;
import com.ss.editor.ui.controller.model.node.spatial.terrain.TerrainQuadModelNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import tonegod.emitter.ParticleEmitterNode;
import tonegod.emitter.influencers.ParticleInfluencer;

import java.nio.Buffer;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The factory to create the {@link ModelNode} of an element.
 *
 * @author JavaSabr
 */
public class ModelNodeFactory {

    /**
     * The node id generator.
     */
    @NotNull
    private static final AtomicLong ID_GENERATOR = new AtomicLong();

    /** Returns null for elements that have no representation in the tree. */
    @Nullable
    public static ModelNode<?> createFor(@Nullable final Object element) {
        final long objectId = ID_GENERATOR.incrementAndGet();
        return switch (element) {
            case Vector3f value -> new PositionModelNode(value, objectId);
            case VertexBuffer value -> new VertexBufferModelNode(value, objectId);
            case Buffer value -> new BufferModelNode(value, objectId);
            case VehicleWheel value -> new VehicleWheelModelNode(value, objectId);
            case MotionPath value -> new MotionPathModelNode(value, objectId);
            case ChildCollisionShape value -> new ChildCollisionShapeModelNode(value, objectId);
            case CollisionShape value -> getCollisionShapeModelNode(value, objectId);
            case LayersRoot value -> new LayersRootModelNode(value, objectId);
            case Animation value -> new AnimationModelNode(value, objectId);
            case BoneTrack value -> new AnimationBoneTrackModelNode(value, objectId);
            case EffectTrack value -> new AnimationEffectTrackModelNode(value, objectId);
            case AudioTrack value -> new AnimationAudioTrackModelNode(value, objectId);
            case SpatialTrack value -> new AnimationSpatialTrackModelNode(value, objectId);
            case MotionEvent value -> new MotionEventModelNode(value, objectId);
            case KinematicRagdollControl value -> new RagdollControlModelNode(value, objectId);
            case VehicleControl value -> new VehicleControlModelNode(value, objectId);
            case SkeletonControl value -> new SkeletonControlModelNode(value, objectId);
            case CharacterControl value -> new CharacterControlModelNode(value, objectId);
            case RigidBodyControl value -> new RigidBodyControlModelNode(value, objectId);
            case AnimControl value -> new AnimationControlModelNode(value, objectId);
            case Control value -> new ControlModelNode<>(value, objectId);
            case Light value -> getLightModelNode(value, objectId);
            case ParticleEmitter value -> new ParticleEmitterModelNode(value, objectId);
            case EmitterShape value -> getEmitterShapeModelNode(value, objectId);
            case com.jme3.effect.influencers.ParticleInfluencer value ->
                    getParticleInfluencerModelNode(value, objectId);
            case TerrainGrid value -> new TerrainGridModelNode(value, objectId);
            case TerrainQuad value -> new TerrainQuadModelNode(value, objectId);
            case SceneNode value -> new SceneNodeModelNode(value, objectId);
            case SceneLayer value -> new SceneLayerModelNode(value, objectId);
            case ParticleEmitterNode value -> new Toneg0dParticleEmitterNodeModelNode(value, objectId);
            case Toneg0dParticleInfluencers value -> new Toneg0dParticleInfluencersModelNode(value, objectId);
            case ParticleInfluencer value -> new Toneg0dParticleInfluencerModelNode(value, objectId);
            case Mesh value -> new MeshModelNode(value, objectId);
            case Geometry value -> new GeometryModelNode<>(value, objectId);
            case AudioNode value -> new AudioModelNode(value, objectId);
            case AssetLinkNode value -> new AssetLinkNodeModelNode(value, objectId);
            case Node value -> new NodeModelNode<>(value, objectId);
            case null, default -> null;
        };
    }

    @NotNull
    private static ModelNode<?> getParticleInfluencerModelNode(@NotNull final com.jme3.effect.influencers.ParticleInfluencer element, final long objectId) {
        return switch (element) {
            case EmptyParticleInfluencer value -> new EmptyParticleInfluencerModelNode(value, objectId);
            case RadialParticleInfluencer value -> new RadialParticleInfluencerModelNode(value, objectId);
            case DefaultParticleInfluencer value -> new DefaultParticleInfluencerModelNode(value, objectId);
            default -> new ParticleInfluencerModelNode(element, objectId);
        };
    }

    @NotNull
    private static ModelNode<?> getCollisionShapeModelNode(@NotNull final CollisionShape element, final long objectId) {
        return switch (element) {
            case BoxCollisionShape value -> new BoxCollisionShapeModelNode(value, objectId);
            case CapsuleCollisionShape value -> new CapsuleCollisionShapeModelNode(value, objectId);
            case CompoundCollisionShape value -> new ComputedCollisionShapeModelNode(value, objectId);
            case ConeCollisionShape value -> new ConeCollisionShapeModelNode(value, objectId);
            case CylinderCollisionShape value -> new CylinderCollisionShapeModelNode(value, objectId);
            case GImpactCollisionShape value -> new GImpactCollisionShapeModelNode(value, objectId);
            case HullCollisionShape value -> new HullCollisionShapeModelNode(value, objectId);
            case MeshCollisionShape value -> new MeshCollisionShapeModelNode(value, objectId);
            case PlaneCollisionShape value -> new PlaneCollisionShapeModelNode(value, objectId);
            case SphereCollisionShape value -> new SphereCollisionShapeModelNode(value, objectId);
            default -> new CollisionShapeModelNode<>(element, objectId);
        };
    }

    @NotNull
    private static ModelNode<?> getLightModelNode(@NotNull final Light element, final long objectId) {
        return switch (element) {
            case LightProbe value -> new LightProbeModelNode(value, objectId);
            case AmbientLight value -> new AmbientLightModelNode(value, objectId);
            case DirectionalLight value -> new DirectionalLightModelNode(value, objectId);
            case SpotLight value -> new SpotLightModelNode(value, objectId);
            case PointLight value -> new PointLightModelNode(value, objectId);
            default -> throw new IllegalArgumentException("Unsupported light " + element);
        };
    }

    @NotNull
    private static ModelNode<?> getEmitterShapeModelNode(@NotNull final EmitterShape element, final long objectId) {
        return switch (element) {
            case EmitterBoxShape value -> new EmitterBoxShapeModelNode(value, objectId);
            case EmitterSphereShape value -> new EmitterSphereShapeModelNode(value, objectId);
            case EmitterPointShape value -> new EmitterPointShapeModelNode(value, objectId);
            case EmitterMeshConvexHullShape value -> new EmitterMeshConvexHullShapeModelNode(value, objectId);
            case EmitterMeshFaceShape value -> new EmitterMeshFaceShapeModelNode(value, objectId);
            case EmitterMeshVertexShape value -> new EmitterMeshVertexShapeModelNode(value, objectId);
            default -> new EmitterShapeModelNode(element, objectId);
        };
    }

    @NotNull
    public static PositionModelNode createPosition(@NotNull final Vector3f position) {
        return new PositionModelNode(position, ID_GENERATOR.incrementAndGet());
    }
}
