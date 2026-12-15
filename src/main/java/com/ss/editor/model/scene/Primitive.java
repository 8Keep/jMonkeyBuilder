package com.ss.editor.model.scene;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import com.jme3.scene.shape.Sphere;
import java.util.HashSet;

/** Basic blockout objects with editable, embedded materials and no external asset dependencies. */
public enum Primitive {
    EMPTY("Empty node"), CUBE("Cube"), SPHERE("Sphere"), CYLINDER("Cylinder"), FLOOR("Floor");

    private final String label;

    Primitive(String label) {
        this.label = label;
    }

    public String label() { return label; }

    public Spatial create(AssetManager assets, Node parent) {
        String name = uniqueName(parent, label);
        if (this == EMPTY) return new Node(name);
        var mesh = switch (this) {
            case CUBE -> new Box(.5f, .5f, .5f);
            case SPHERE -> new Sphere(24, 32, .5f);
            case CYLINDER -> new Cylinder(2, 32, .5f, 1f, true);
            case FLOOR -> new Box(5, .05f, 5);
            default -> throw new IllegalStateException();
        };
        var geometry = new Geometry(name, mesh);
        if (this == CYLINDER) geometry.rotate(FastMath.HALF_PI, 0, 0);
        var material = new Material(assets, "Common/MatDefs/Light/Lighting.j3md");
        material.setBoolean("UseMaterialColors", true);
        var color = this == FLOOR ? new ColorRGBA(.23f, .28f, .34f, 1) : new ColorRGBA(.73f, .77f, .82f, 1);
        material.setColor("Diffuse", color);
        material.setColor("Ambient", color.clone());
        geometry.setMaterial(material);
        return geometry;
    }

    static String uniqueName(Node parent, String base) {
        var names = new HashSet<String>();
        for (var child : parent.getChildren()) names.add(child.getName());
        String name = base;
        for (int i = 2; names.contains(name); i++) name = base + " " + i;
        return name;
    }
}
