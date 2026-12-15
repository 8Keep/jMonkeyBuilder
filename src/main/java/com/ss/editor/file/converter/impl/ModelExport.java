package com.ss.editor.file.converter.impl;

import com.jme3.asset.AssetManager;
import com.jme3.asset.MaterialKey;
import com.jme3.export.binary.BinaryExporter;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.ss.editor.file.AtomicFiles;
import com.ss.editor.serializer.MaterialSerializer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/** Immutable dialog choices. A null material directory keeps embedded materials in the model. */
record ModelExport(Path project, Path directory, String filename, @Nullable Path materials, boolean overwriteMaterials) {
    void write(AssetManager assets, Supplier<Spatial> load) throws IOException {
        if (filename.length() <= 4 || !filename.toLowerCase(Locale.ROOT).endsWith(".j3o")
                || filename.contains("/") || filename.contains("\\") || filename.contains(":")) {
            throw new IOException("Expected a .j3o file name in the selected folder");
        }
        Path root = project.toRealPath();
        Path destination = checkedDirectory(root, directory).resolve(filename);
        Path materialFolder = materials == null ? null : checkedDirectory(root, materials);
        var expected = AtomicFiles.Revision.read(destination);
        Spatial model = load.get();
        if (materialFolder != null) extractMaterials(assets, root, materialFolder, model);
        AtomicFiles.replace(destination, expected, temporary -> {
            try (var out = Files.newOutputStream(temporary)) {
                new BinaryExporter().save(model, out);
            }
        });
    }

    private static Path checkedDirectory(Path root, Path folder) throws IOException {
        var path = folder.toRealPath();
        if (!path.startsWith(root) || !Files.isDirectory(path)) {
            throw new IOException("Choose a folder inside " + root);
        }
        return path;
    }

    private void extractMaterials(AssetManager assets, Path root, Path folder, Spatial model) throws IOException {
        var pending = new ArrayList<Geometry>();
        model.depthFirstTraversal(spatial -> {
            if (spatial instanceof Geometry geometry && geometry.getMaterial() != null
                    && geometry.getMaterial().getKey() == null) pending.add(geometry);
        });
        var used = new HashSet<String>();
        for (var geometry : pending) {
            var material = geometry.getMaterial();
            String name = material.getName();
            if (name == null || name.isBlank()) {
                var part = geometry.getName();
                name = "embedded-mat-" + (part == null || part.isBlank() ? "geom" : part);
            }
            // Imported names are labels, never paths. Avoid collisions on case-insensitive filesystems.
            String base = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
            String unique = base;
            for (int i = 1; !used.add(unique.toLowerCase(Locale.ROOT)); i++) unique = base + "_" + i;
            var file = folder.resolve(unique + ".j3m");
            var previous = AtomicFiles.Revision.read(file);
            if (!previous.exists() || overwriteMaterials) {
                AtomicFiles.replace(file, previous, temp -> Files.writeString(temp, MaterialSerializer.serializeToString(material)));
            }
            var key = new MaterialKey(root.relativize(file).toString().replace('\\', '/'));
            assets.deleteFromCache(key);
            geometry.setMaterial(assets.loadAsset(key));
        }
    }
}
