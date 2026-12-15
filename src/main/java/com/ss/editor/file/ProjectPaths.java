package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Validate both lexical containment and the real parent when a path passes through a link. */
public final class ProjectPaths {
    private ProjectPaths() {}

    /** A deleted document can be recreated, provided its parent still belongs to this project. */
    public static void checkWrite(Path root, Path file) throws IOException {
        if (root == null) throw new IOException("No active project");
        Path base = root.toAbsolutePath().normalize();
        Path target = base.resolve(file).normalize();
        if (target.equals(base) || !target.startsWith(base) || Files.isSymbolicLink(target)
                || !target.getParent().toRealPath().startsWith(base.toRealPath())) {
            throw new IOException("Cannot write outside the project or through a symbolic link at " + target);
        }
    }

    public static Path existingFile(Path root, Path path) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Path resolved = base.resolve(path).normalize();
        if (!resolved.startsWith(base) || !Files.isRegularFile(resolved)) return null;
        return resolved.toRealPath().startsWith(base.toRealPath()) ? resolved : null;
    }
}
