package com.ss.editor.play;

import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Spatial;
import com.ss.editor.util.LayerVisibility;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** A point-in-time scene export. No saving of painted textures, history changes or editor overlays. */
public record SceneSnapshot(Path project, Path file, Vector3f eye, Quaternion orientation, float fov)
        implements AutoCloseable {
    public static SceneSnapshot export(Path project, Spatial model, Camera camera) throws IOException {
        Path file = Files.createTempFile("jmb-preview-", ".j3s");
        try {
            try (var output = Files.newOutputStream(file)) {
                LayerVisibility.export(model, output);
            }
            return new SceneSnapshot(project, file, camera.getLocation().clone(), camera.getRotation().clone(),
                    camera.getFov());
        } catch (IOException | RuntimeException ex) {
            Files.deleteIfExists(file);
            throw ex;
        }
    }

    public void configure(Camera camera) {
        camera.setLocation(eye);
        camera.setRotation(orientation);
        camera.setFrustumPerspective(fov, (float) camera.getWidth() / camera.getHeight(), .1f, 10000);
    }

    List<String> arguments() {
        var args = new ArrayList<>(List.of(project.toString(), file.toString()));
        for (float v : new float[]{eye.x, eye.y, eye.z, orientation.getX(), orientation.getY(),
                orientation.getZ(), orientation.getW(), fov}) args.add(Float.toString(v));
        return args;
    }

    static SceneSnapshot parse(String[] args) {
        var v = new float[8];
        for (int i = 0; i < v.length; i++) v[i] = Float.parseFloat(args[i + 2]);
        return new SceneSnapshot(Path.of(args[0]), Path.of(args[1]), new Vector3f(v[0], v[1], v[2]),
                new Quaternion(v[3], v[4], v[5], v[6]), v[7]);
    }

    @Override public void close() throws IOException { Files.deleteIfExists(file); }
}
