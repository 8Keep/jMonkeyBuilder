package com.ss.editor.file;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AssetTrashTest {
    @TempDir Path folder;

    @Test
    void restoreDirectoryAcrossSessionsWithoutTouchingOtherAssets() throws IOException {
        var project = Files.createDirectory(folder.resolve("project"));
        var store = folder.resolve("trash");
        var models = Files.createDirectory(project.resolve("models"));
        Files.writeString(models.resolve("box.j3o"), "model");
        var material = Files.writeString(project.resolve("shared.j3m"), "material");

        new AssetTrash(project, store).move(models);
        assertFalse(Files.exists(models));
        assertEquals("material", Files.readString(material));
        var nextSession = new AssetTrash(project, store);
        var entry = nextSession.entries().getFirst();
        assertEquals(Path.of("models"), entry.original());
        assertEquals(models, nextSession.restore(entry));
        assertEquals("model", Files.readString(models.resolve("box.j3o")));
        assertTrue(nextSession.entries().isEmpty());
    }

    @Test
    void neverOverwritesNewWorkOrMovesTheRoot() throws IOException {
        var project = Files.createDirectory(folder.resolve("game"));
        var trash = new AssetTrash(project, folder.resolve("trash"));
        var old = Files.writeString(project.resolve("model.j3o"), "old");
        assertThrows(IOException.class, () -> trash.move(project));
        assertThrows(IOException.class, () -> trash.move(folder));
        trash.move(old);
        Files.writeString(old, "new");
        assertThrows(FileAlreadyExistsException.class, () -> trash.restore(trash.entries().getFirst()));
        assertEquals("new", Files.readString(old));
        assertEquals(1, trash.entries().size());
    }
}
