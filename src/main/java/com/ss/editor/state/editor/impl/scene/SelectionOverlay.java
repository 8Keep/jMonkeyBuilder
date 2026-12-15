package com.ss.editor.state.editor.impl.scene;

import com.jme3.bounding.BoundingBox;
import com.jme3.bounding.BoundingSphere;
import com.jme3.bounding.BoundingVolume;
import com.jme3.effect.ParticleEmitter;
import com.jme3.material.Material;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.debug.WireBox;
import com.ss.editor.scene.EditorAudioNode;
import com.ss.editor.scene.EditorLightNode;
import java.util.List;

/** Keep overlay draw calls bounded, even when a marquee covers thousands of objects. */
final class SelectionOverlay {
    static final int INDIVIDUAL_LIMIT = 48;

    private final Node shapes = new Node("Selection");
    private final WireBox unit = new WireBox(1, 1, 1);
    private final BoundingBox aggregate = new BoundingBox();
    private final BoundingBox point = new BoundingBox();
    private final Material material;
    private List<Spatial> selected = List.of();
    private boolean outline;

    SelectionOverlay(Node tools, Material material) {
        this.material = material;
        material.getAdditionalRenderState().setDepthWrite(false);
        material.getAdditionalRenderState().setDepthTest(false);
        shapes.setQueueBucket(RenderQueue.Bucket.Transparent);
        shapes.setShadowMode(RenderQueue.ShadowMode.Off);
        tools.attachChild(shapes);
    }

    void show(boolean visible) {
        shapes.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void select(List<Spatial> targets) {
        selected = targets;
        shapes.detachAllChildren();
        outline = selected.size() == 1 && selected.getFirst() instanceof Geometry geometry
                && !(geometry instanceof ParticleEmitter) && geometry.getMesh() != null;
        int count = targets.size() > INDIVIDUAL_LIMIT ? 1 : targets.size();
        for (int i = 0; i < count; i++) {
            var mesh = outline ? ((Geometry) targets.getFirst()).getMesh() : unit;
            var shape = new Geometry("SelectionShape", mesh);
            shape.setMaterial(material);
            shapes.attachChild(shape);
        }
        update();
    }

    void update() {
        if (selected.isEmpty() || shapes.getLocalCullHint() == Spatial.CullHint.Always) return;
        if (outline) {
            shapes.getChild(0).setLocalTransform(selected.getFirst().getWorldTransform());
        } else if (selected.size() > INDIVIDUAL_LIMIT) {
            var first = selected.getFirst();
            var firstBound = first.getWorldBound();
            aggregate.setCenter(firstBound == null ? first.getWorldTranslation() : firstBound.getCenter());
            aggregate.setXExtent(0);
            aggregate.setYExtent(0);
            aggregate.setZExtent(0);
            for (var item : selected) {
                var bound = item.getWorldBound();
                if (bound == null) {
                    point.setCenter(item.getWorldTranslation());
                    bound = point;
                }
                aggregate.mergeLocal(bound);
            }
            fit(shapes.getChild(0), aggregate, aggregate.getCenter());
        } else {
            for (int i = 0; i < selected.size(); i++) {
                Spatial item = selected.get(i);
                if (item instanceof EditorLightNode light) item = light.getModel();
                else if (item instanceof EditorAudioNode audio) item = audio.getModel();
                if (item != null) fit(shapes.getChild(i), item.getWorldBound(), item.getWorldTranslation());
            }
        }
    }

    // A world bound is already scaled and rotated. Applying its object's transform again distorts it.
    private static void fit(Spatial shape, BoundingVolume bound, Vector3f fallback) {
        var position = bound == null ? fallback : bound.getCenter();
        if (!shape.getLocalTranslation().equals(position)) shape.setLocalTranslation(position);
        if (bound instanceof BoundingBox box) {
            var scale = shape.getLocalScale();
            float x = Math.max(.001f, box.getXExtent());
            float y = Math.max(.001f, box.getYExtent());
            float z = Math.max(.001f, box.getZExtent());
            if (scale.x != x || scale.y != y || scale.z != z) shape.setLocalScale(x, y, z);
        } else {
            float radius = bound instanceof BoundingSphere sphere ? sphere.getRadius() : .15f;
            if (shape.getLocalScale().x != radius) shape.setLocalScale(radius);
        }
    }
}
