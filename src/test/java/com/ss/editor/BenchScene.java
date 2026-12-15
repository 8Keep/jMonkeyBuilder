package com.ss.editor;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import java.util.Random;

/** Fixed geometry, materials and seed. Keep separate draw calls to exercise traversal and culling. */
final class BenchScene {
    private final Box box = new Box(1, 1, 1);
    private final Material[] materials;

    BenchScene(AssetManager assets) {
        int[] colors = {0x233648, 0x395365, 0x5d8390, 0x9bccc2, 0xf8be79, 0xe67753, 0xe9ddba};
        materials = new Material[colors.length];
        for (int i = 0; i < colors.length; i++) {
            var material = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
            material.setColor("Color", new ColorRGBA().fromIntRGBA((colors[i] << 8) | 255));
            materials[i] = material;
        }
    }

    Node district() {
        var root = new Node("Harbour");
        var random = new Random(42);
        add(root, "Roads", 0, 0, -.25f, 0, 36, .2f, 36);
        for (int i = 0; i < 16; i++) {
            var block = new Node("Block " + i);
            root.attachChild(block);
            for (int j = 0; j < 16; j++) {
                var tower = new Node("Tower " + i + "-" + j);
                block.attachChild(tower);
                tower.setLocalTranslation(position(i), 0, position(j));
                float height = 1 + random.nextFloat() * 8;
                int color = random.nextInt(3, 7);
                add(tower, "Base", 1, 0, .1f, 0, 1.95f, .1f, 1.95f);
                add(tower, "Facade", color, 0, .2f + height, 0, 1.35f, height, 1.35f);
                add(tower, "Roof", 2, 0, height * 2 + .3f, 0, 1.36f, .1f, 1.36f);
                add(tower, "Plant", 1, .4f, height * 2 + .65f, .4f, .6f, .3f, .55f);
            }
        }
        return root;
    }

    private float position(int i) {
        return (i - 7.5f) * 4 + (i / 4 - 1.5f) * 2;
    }

    private void add(Node parent, String name, int color, float x, float y, float z, float w, float h, float d) {
        var geometry = new Geometry(name, box);
        geometry.setMaterial(materials[color]);
        geometry.setLocalTranslation(x, y, z);
        geometry.setLocalScale(w, h, d);
        parent.attachChild(geometry);
    }
}
