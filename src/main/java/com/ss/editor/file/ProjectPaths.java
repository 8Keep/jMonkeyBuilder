package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Validate both lexical containment and the real parent when a path passes through a link. */
public final class ProjectPaths {
    private ProjectPaths() {}

    public static Path existingFile(Path root, Path path) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Path resolved = base.resolve(path).normalize();
        if (!resolved.startsWith(base) || !Files.isRegularFile(resolved)) return null;
        return resolved.toRealPath().startsWith(base.toRealPath()) ? resolved : null;
    }
}
