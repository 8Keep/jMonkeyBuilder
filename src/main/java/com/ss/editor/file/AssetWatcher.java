package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static java.nio.file.StandardWatchEventKinds.*;

/** One worker owns registration, indexing and notifications for the lifetime of a project. */
public final class AssetWatcher implements AutoCloseable {
    public enum Kind { CREATED, CHANGED, DELETED, RESCAN }
    public record Change(Kind kind, Path path, boolean directory) {}

    private final Path root;
    private final WatchService service;
    private final Map<Path, WatchKey> directories = new HashMap<>();
    private final AssetIndex index = new AssetIndex();
    private final CompletableFuture<AssetIndex> ready = new CompletableFuture<>();
    private final System.Logger logger = System.getLogger(AssetWatcher.class.getName());
    private volatile boolean closed;

    public AssetWatcher(Path root) throws IOException {
        this.root = root;
        service = root.getFileSystem().newWatchService();
    }

    public AssetIndex index() { return index; }
    public CompletableFuture<AssetIndex> ready() { return ready.copy(); }

    public void start(Consumer<List<Change>> listener) {
        Thread.ofPlatform().name("asset-watcher").daemon().start(() -> {
            try {
                scan(root);
                ready.complete(index);
                while (!closed) {
                    var changes = drain(service.take());
                    if (!changes.isEmpty()) listener.accept(changes);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (ClosedWatchServiceException ignored) {
                // Closing the workspace also wakes a blocked take().
            } catch (IOException | RuntimeException error) {
                ready.completeExceptionally(error);
                if (!closed) logger.log(System.Logger.Level.WARNING, "Cannot watch " + root, error);
            } finally {
                close();
            }
        });
    }

    private static boolean ignored(Path path) {
        String name = path.getFileName().toString();
        return name.equals(".git") || name.equals(".jme3-spaceshift-editor") || name.equals(".jmonkeybuilder")
                || AtomicFiles.isStagingFile(path);
    }

    private void scan(Path start) throws IOException {
        Files.walkFileTree(start, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attrs) throws IOException {
                if (closed) return FileVisitResult.TERMINATE;
                if (!directory.equals(root) && ignored(directory)) return FileVisitResult.SKIP_SUBTREE;
                directories.put(directory, directory.register(service, ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY));
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (closed) return FileVisitResult.TERMINATE;
                if (attrs.isRegularFile() && !ignored(file)) index.add(root.relativize(file));
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFileFailed(Path file, IOException e) throws IOException {
                if (file.equals(root)) throw e;
                logger.log(System.Logger.Level.DEBUG, "Skipping " + file, e);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** Coalesce a burst to the last state of each path, including editors that replace files by rename. */
    private List<Change> drain(WatchKey key) {
        Path folder = (Path) key.watchable();
        var events = new LinkedHashSet<Path>();
        boolean overflow = false;
        for (WatchEvent<?> event : key.pollEvents()) {
            if (event.kind() == OVERFLOW) {
                overflow = true;
                continue;
            }
            Path path = folder.resolve((Path) event.context());
            if (!ignored(path)) events.add(path);
        }
        if (!key.reset() && folder.equals(root)) {
            return List.of(new Change(Kind.RESCAN, root, true));
        }
        if (overflow) return List.of(new Change(Kind.RESCAN, root, true));

        var changed = new ArrayList<Change>();
        events.forEach(path -> {
            Path relative = root.relativize(path);
            if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
                if (directories.containsKey(path)) return;
                try {
                    scan(path);
                    changed.add(new Change(Kind.CREATED, path, true));
                } catch (IOException e) {
                    logger.log(System.Logger.Level.DEBUG, "Directory changed while indexing " + path, e);
                }
            } else if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                boolean added = index.add(relative);
                changed.add(new Change(added ? Kind.CREATED : Kind.CHANGED, path, false));
            } else {
                boolean directory = directories.containsKey(path);
                if (directory) unregister(path);
                index.remove(relative, directory);
                changed.add(new Change(Kind.DELETED, path, directory));
            }
        });
        return changed;
    }

    private void unregister(Path path) {
        directories.entrySet().removeIf(entry -> {
            if (!entry.getKey().startsWith(path)) return false;
            entry.getValue().cancel();
            return true;
        });
    }

    @Override
    public void close() {
        closed = true;
        ready.cancel(false);
        try {
            service.close();
        } catch (IOException e) {
            logger.log(System.Logger.Level.WARNING, "Cannot close watch service", e);
        }
    }
}
