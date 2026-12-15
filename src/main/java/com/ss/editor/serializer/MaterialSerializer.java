package com.ss.editor.serializer;

import com.jme3.material.Material;
import com.jme3.material.plugin.export.material.J3MExporter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Use the engine's material syntax, including typed parameters and sampler settings. */
public final class MaterialSerializer {
    private MaterialSerializer() {}

    public static String serializeToString(Material material) {
        var bytes = new ByteArrayOutputStream();
        try {
            new J3MExporter().save(material, bytes);
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot serialize material " + material.getName(), error);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
