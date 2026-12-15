package com.ss.editor.file;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/** Per-project recovery area, outside the asset tree. A failed move never falls back to deletion. */
public final class AssetTrash {
    public record Entry(Path original, Instant removed, Path directory) {}

    private final Path root;
    private final Path store;

    public AssetTrash(Path root, Path store) {
        this.root = root.toAbsolutePath().normalize();
        this.store = store.toAbsolutePath().normalize();
    }

    public void move(Path asset) throws IOException {
        Path source = checked(asset);
        if (store.startsWith(source)) throw new IOException("Cannot move the recovery folder into itself");
        Files.createDirectories(store);
        if (!Files.getFileStore(source).equals(Files.getFileStore(store))) {
            throw new IOException("Asset and recovery folder are on different volumes. No files were moved.");
        }
        Path directory = Files.createTempDirectory(store, "removed-");
        Path metadata = directory.resolve("path");
        try {
            Files.writeString(metadata, root.relativize(source).toString(), StandardOpenOption.CREATE_NEW);
            Files.move(source, directory.resolve("asset"), StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.deleteIfExists(metadata);
            Files.deleteIfExists(directory);
            throw e;
        }
    }

    public List<Entry> entries() throws IOException {
        if (!Files.isDirectory(store)) return List.of();
        var result = new ArrayList<Entry>();
        try (var directories = Files.newDirectoryStream(store, "removed-*")) {
            for (Path directory : directories) {
                var path = directory.resolve("path");
                try {
                    if (!Files.isDirectory(directory, NOFOLLOW_LINKS) || !Files.isRegularFile(path, NOFOLLOW_LINKS)
                            || !Files.exists(directory.resolve("asset"), NOFOLLOW_LINKS)) continue;
                    var original = Path.of(Files.readString(path));
                    if (original.isAbsolute() || original.toString().isEmpty() || original.startsWith("..")
                            || !original.equals(original.normalize())) continue;
                    result.add(new Entry(original, Files.getLastModifiedTime(path).toInstant(), directory));
                } catch (InvalidPathException | IOException e) {
                    // Keep a damaged record on disk for recovery without hiding the remaining entries.
                    System.getLogger(AssetTrash.class.getName()).log(System.Logger.Level.WARNING,
                            "Unreadable trash record " + path, e);
                }
            }
        }
        result.sort(Comparator.comparing(Entry::removed).reversed());
        return List.copyOf(result);
    }

    public Path restore(Entry entry) throws IOException {
        Path directory = entry.directory().toAbsolutePath().normalize();
        if (!store.equals(directory.getParent()) || !Files.isDirectory(directory, NOFOLLOW_LINKS)) {
            throw new IOException("Unknown recovery entry");
        }
        Path target = checked(entry.original());
        // A same-name replacement might have been created since deletion. Never replace it.
        Files.move(directory.resolve("asset"), target);
        Files.deleteIfExists(directory.resolve("path"));
        Files.delete(directory);
        return target;
    }

    private Path checked(Path path) throws IOException {
        Path target = root.resolve(path).normalize();
        if (!target.startsWith(root) || target.equals(root) || Files.isSymbolicLink(target)
                || !target.getParent().toRealPath().startsWith(root.toRealPath())) {
            throw new IOException("Expected a file or folder inside " + root);
        }
        return target;
    }
}
