package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AssetIndexTest {
    @TempDir Path root;

    @Test
    void ranksBasenamesAndMatchesAllWordsRegardlessOfCase() {
        var index = new AssetIndex();
        for (var name : List.of("brick/tile.j3m", "models/brick.j3m", "models/darkBrick.j3m",
                "models/brick_wall.j3m", "models/pbr.j3md", "models2/pbr.j3md")) {
            index.add(Path.of(name));
        }
        assertEquals(List.of("models/brick.j3m", "models/brick_wall.j3m"), index.search("BRICK", 2));
        assertEquals(List.of("models/darkBrick.j3m"), index.search("dark models", 50));
        index.remove(Path.of("models"), true);
        assertEquals(List.of("models2/pbr.j3md"), index.materialDefinitions());
        assertEquals(2, index.size());
    }

    @Test
    void watchesReplacementsAndPopulatedDirectoriesMovedIntoTheProject() throws Exception {
        Path project = Files.createDirectory(root.resolve("game"));
        Path file = Files.writeString(project.resolve("ball.j3m"), "old");
        Files.createFile(project.resolve(".jmb-save-123.tmp"));
        Files.createFile(Files.createDirectory(project.resolve(".git")).resolve("metadata"));
        var queue = new LinkedBlockingQueue<AssetWatcher.Change>();
        try (var watcher = new AssetWatcher(project)) {
            watcher.start(queue::addAll);
            AssetIndex index = watcher.ready().get(10, TimeUnit.SECONDS);
            assertEquals(1, index.size());
            AtomicFiles.replace(file, AtomicFiles.Revision.read(file), temp -> Files.writeString(temp, "new"));
            await(queue, file, AssetWatcher.Kind.CHANGED);
            Path folder = Files.createDirectories(root.resolve("pack/deep"));
            Files.writeString(folder.resolve("test.j3md"), "material");
            Files.move(root.resolve("pack"), project.resolve("pack"));
            await(queue, project.resolve("pack"), AssetWatcher.Kind.CREATED);
            assertEquals(List.of("pack/deep/test.j3md"), index.materialDefinitions());
            Files.delete(project.resolve("pack/deep/test.j3md"));
            await(queue, project.resolve("pack/deep/test.j3md"), AssetWatcher.Kind.DELETED);
            assertEquals(1, index.size());
        }
    }

    private static void await(LinkedBlockingQueue<AssetWatcher.Change> queue, Path path, AssetWatcher.Kind kind)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < deadline) {
            var event = queue.poll(100, TimeUnit.MILLISECONDS);
            if (event == null) continue;
            assertFalse(AtomicFiles.isStagingFile(event.path()));
            if (path.equals(event.path()) && event.kind() == kind) return;
        }
        fail("Expected " + kind + " for " + path);
    }

    @Test
    void missingAndEscapingAssetsAreRejected() throws IOException {
        Path game = Files.createDirectory(root.resolve("assets"));
        Path outside = Files.writeString(root.resolve("private.txt"), "outside");
        Path inside = Files.writeString(game.resolve("readme.txt"), "inside");
        assertNull(ProjectPaths.existingFile(game, Path.of("../private.txt")));
        ProjectPaths.checkWrite(game, game.resolve("deleted.txt"));
        assertThrows(IOException.class, () -> ProjectPaths.checkWrite(game, outside));
        assertNull(ProjectPaths.existingFile(game, outside));
        assertNull(ProjectPaths.existingFile(game, Path.of("missing")));
        assertEquals(inside, ProjectPaths.existingFile(game, Path.of("readme.txt")));
        if (System.getProperty("os.name").startsWith("Linux")) {
            Files.createSymbolicLink(game.resolve("escape"), root);
            assertNull(ProjectPaths.existingFile(game, Path.of("escape/private.txt")));
            assertThrows(IOException.class, () -> ProjectPaths.checkWrite(game, game.resolve("escape/recreated.txt")));
        }
    }
}
