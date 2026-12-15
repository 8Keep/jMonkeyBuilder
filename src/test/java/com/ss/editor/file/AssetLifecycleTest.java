package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class AssetLifecycleTest {
    @TempDir Path folder;

    @ParameterizedTest @CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void coalescedReplacementKeepsOnlyTheNewAssetAndWatchesItsChildren(boolean wasFolder, boolean nowFolder)
            throws Exception {
        var project = Files.createDirectory(folder.resolve("project"));
        var target = project.resolve("pack");
        var ready = new CountDownLatch(1);
        var resume = new CountDownLatch(1);
        var changes = new LinkedBlockingQueue<AssetWatcher.Change>();
        createAsset(target, wasFolder, "old");
        createAsset(folder.resolve("replacement"), nowFolder, "new");

        try (var watcher = new AssetWatcher(project)) {
            watcher.start(batch -> {
                if (ready.getCount() > 0) {
                    ready.countDown();
                    try {
                        resume.await(8, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                changes.addAll(batch);
            });
            var index = watcher.ready().get(8, TimeUnit.SECONDS);
            Files.writeString(project.resolve("gate"), "hold watcher");
            try {
                assertTrue(ready.await(8, TimeUnit.SECONDS));
                Files.move(target, folder.resolve("old"));
                Files.move(folder.resolve("replacement"), target);
                Files.writeString(project.resolve("done"), "barrier");
            } finally {
                resume.countDown();
            }
            await(changes, project.resolve("done"));
            assertEquals(List.of("done", "gate", nowFolder ? "pack/new.j3md" : "pack"), index.search("", 20));
            assertEquals(nowFolder ? List.of("pack/new.j3md") : List.of(), index.materialDefinitions());
            if (nowFolder) {
                var next = Files.writeString(target.resolve("next.png"), "next");
                await(changes, next);
                assertEquals(List.of("pack/next.png"), index.search("next", 1));
            }
        }
    }

    private static void createAsset(Path target, boolean directory, String contents) throws IOException {
        if (directory) Files.createDirectory(target);
        Files.writeString(directory ? target.resolve(contents + ".j3md") : target, contents);
    }

    private static void await(LinkedBlockingQueue<AssetWatcher.Change> queue, Path expected) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < deadline) {
            var event = queue.poll(100, TimeUnit.MILLISECONDS);
            if (event != null && event.path().equals(expected)) return;
        }
        fail("No event for " + expected);
    }

    @Test void aBrokenTrashRecordDoesNotPreventRecoveryOfOtherFiles() throws IOException {
        var project = Files.createDirectory(folder.resolve("assets"));
        var trash = folder.resolve("trash");
        var recovery = new AssetTrash(project, trash);
        var file = Files.writeString(project.resolve("map.j3s"), "saved");
        recovery.move(file);
        for (String name : List.of("bad", "outside", "empty")) {
            var record = Files.createDirectory(trash.resolve("removed-" + name));
            Files.writeString(record.resolve("path"), switch (name) {
                case "bad" -> "bad\0name";
                case "outside" -> "../outside.txt";
                default -> "";
            });
            Files.writeString(record.resolve("asset"), "unrecognized");
        }
        var candidates = recovery.entries();
        assertEquals(1, candidates.size());
        assertEquals(file, recovery.restore(candidates.getFirst()));
        assertEquals("saved", Files.readString(file));
        assertTrue(Files.exists(trash.resolve("removed-bad/asset")));
    }

    @Test void restoringAfterParentDeletionKeepsTheRecoverableCopy() throws IOException {
        var project = Files.createDirectory(folder.resolve("project"));
        var trash = new AssetTrash(project, folder.resolve("trash"));
        var folder = Files.createDirectory(project.resolve("scene"));
        var file = Files.writeString(folder.resolve("a.j3s"), "content");
        trash.move(file);
        Files.delete(folder);
        var item = trash.entries().getFirst();
        assertThrows(IOException.class, () -> trash.restore(item));
        Files.createDirectory(folder);
        assertEquals(file, trash.restore(item));
        assertThrows(IOException.class, () -> trash.restore(item));
    }

    @Test @EnabledOnOs({OS.LINUX, OS.MAC})
    void atomicReplacementRetainsPermissionsAndRejectsSymbolicLinks() throws IOException {
        var file = Files.writeString(folder.resolve("asset"), "before");
        var perms = PosixFilePermissions.fromString("rw-r-----");
        Files.setPosixFilePermissions(file, perms);
        var link = Files.createSymbolicLink(folder.resolve("link"), file);
        assertThrows(IOException.class, () -> AtomicFiles.Revision.read(link));
        AtomicFiles.replace(file, AtomicFiles.Revision.read(file), temp -> Files.writeString(temp, "after"));
        assertEquals(perms, Files.getPosixFilePermissions(file));
        assertEquals("after", Files.readString(link));
    }
}
