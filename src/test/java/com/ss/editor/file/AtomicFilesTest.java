package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AtomicFilesTest {
    @TempDir Path root;

    @Test
    void incompleteSerializationDoesNotTruncateTheDocument() throws IOException {
        Path file = Files.writeString(root.resolve("level.j3s"), "original");
        var before = AtomicFiles.Revision.read(file);
        assertThrows(IOException.class, () -> AtomicFiles.replace(file, before, temp -> {
            Files.writeString(temp, "partial");
            throw new IOException("serialization failed");
        }));
        assertEquals("original", Files.readString(file));
        try (var files = Files.list(root)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void detectsAConcurrentWriterWhileSerializing() throws IOException {
        Path file = Files.writeString(root.resolve("notes.txt"), "before");
        var before = AtomicFiles.Revision.read(file);
        assertThrows(IOException.class, () -> AtomicFiles.replace(file, before, temp -> {
            Files.writeString(temp, "mine");
            Files.writeString(file, "theirs instead");
        }));
        assertEquals("theirs instead", Files.readString(file));
    }

    @Test
    void replacementSupportsCreationAndRejectsStaleRevisions() throws IOException {
        Path target = root.resolve("scene.j3s");
        var missing = AtomicFiles.Revision.read(target);
        var saved = AtomicFiles.replace(target, missing, temp -> Files.writeString(temp, "one"));
        saved.verify(target);
        assertThrows(IOException.class, () -> AtomicFiles.replace(target, missing, temp -> fail()));
        var next = AtomicFiles.replace(target, saved, temp -> Files.writeString(temp, "two"));
        assertEquals("two", Files.readString(target));
        next.verify(target);
        Files.delete(target);
        assertThrows(IOException.class, () -> next.verify(target));
    }
}
