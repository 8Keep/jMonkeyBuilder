package com.ss.editor.file;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFileAttributeView;

/** Stage beside the target so readers see either the old file or the complete replacement. */
public final class AtomicFiles {
    private static final String PREFIX = ".jmb-save-";

    private AtomicFiles() {}

    @FunctionalInterface
    public interface Writer {
        void write(Path temporary) throws IOException;
    }

    /** A missing file is distinct from every previous revision, including an empty file. */
    public record Revision(Object key, long size, FileTime modified) {
        public static Revision read(Path path) throws IOException {
            try {
                var attrs = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                if (!attrs.isRegularFile()) throw new IOException("Expected a regular file at " + path);
                return new Revision(attrs.fileKey(), attrs.size(), attrs.lastModifiedTime());
            } catch (NoSuchFileException missing) {
                return new Revision(null, -1, null);
            }
        }

        public boolean exists() {
            return size >= 0;
        }

        public void verify(Path target) throws IOException {
            if (!equals(read(target))) throw new FileSystemException(target.toString(), null,
                    "File changed on disk during the operation");
        }
    }

    public static boolean isStagingFile(Path path) {
        String name = path.getFileName().toString();
        return name.startsWith(PREFIX) && name.endsWith(".tmp");
    }

    public static Revision replace(Path target, Revision expected, Writer writer) throws IOException {
        expected.verify(target);
        Path temporary = Files.createTempFile(target.toAbsolutePath().getParent(), PREFIX, ".tmp");
        try {
            writer.write(temporary);
            try (var output = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                output.force(true);
            }
            var permissions = Files.getFileAttributeView(temporary, PosixFileAttributeView.class);
            if (expected.exists() && permissions != null) {
                permissions.setPermissions(Files.getPosixFilePermissions(target));
            }
            expected.verify(target);
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return Revision.read(target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
