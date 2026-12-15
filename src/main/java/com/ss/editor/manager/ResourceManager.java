package com.ss.editor.manager;

import com.jme3.asset.AssetEventListener;
import com.jme3.asset.AssetKey;
import com.jme3.asset.AssetManager;
import com.ss.editor.Editor;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.file.AssetIndex;
import com.ss.editor.file.AssetWatcher;
import com.ss.editor.ui.event.FXEventManager;
import com.ss.editor.ui.event.impl.*;
import com.ss.rlib.classpath.ClassPathScannerFactory;
import com.ss.rlib.util.array.Array;
import com.ss.rlib.util.array.ArrayFactory;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import javafx.application.Platform;

import static com.ss.editor.FileExtensions.*;
import static com.ss.editor.util.EditorUtil.toAssetPath;
import static com.ss.rlib.util.FileUtils.getFiles;

/** Connects the project index to jME cache invalidation and the editor's FX events. */
public final class ResourceManager implements AssetEventListener {
    private static final System.Logger LOG = System.getLogger(ResourceManager.class.getName());
    private static ResourceManager instance;

    public static synchronized ResourceManager getInstance() {
        if (instance == null) instance = new ResourceManager();
        return instance;
    }

    private final EditorConfig config = EditorConfig.getInstance();
    private final FXEventManager events = FXEventManager.getInstance();
    private final AssetManager assets = Editor.getInstance().getAssetManager();
    private final Map<String, Set<AssetKey<?>>> loaded = new ConcurrentHashMap<>();
    private final Set<String> builtInMaterials = new TreeSet<>();
    private final Array<Path> environments = ArrayFactory.newArray(Path.class);
    private volatile AssetWatcher watcher;

    private ResourceManager() {
        var scanner = ClassPathScannerFactory.newManifestScanner(Editor.class, "Class-Path");
        scanner.scanning(path -> (path.contains("jme3-core") || path.contains("jme3-effects") || path.contains("support"))
                && !path.contains("natives") && !path.contains("sources") && !path.contains("javadoc"));
        Array<String> resources = ArrayFactory.newArray(String.class);
        scanner.getAllResources(resources);
        resources.forEach(name -> {
            if (name.endsWith("." + JME_MATERIAL_DEFINITION)) builtInMaterials.add(name);
        });
        assets.addAssetEventListener(this);
        events.addEventHandler(ChangedCurrentAssetFolderEvent.EVENT_TYPE, event -> refresh());
        events.addEventHandler(RequestedRefreshAssetEvent.EVENT_TYPE, event -> refresh());
        updateAdditionalEnvs();
        watchProject();
    }

    public void updateAdditionalEnvs() {
        environments.clear();
        Path folder = config.getAdditionalEnvs();
        if (folder != null) environments.addAll(getFiles(folder, IMAGE_HDR, IMAGE_TGA, IMAGE_PNG));
    }

    public Array<Path> getAdditionalEnvs() {
        return environments;
    }

    public Array<String> getAvailableMaterialDefinitions() {
        var names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.addAll(builtInMaterials);
        var current = watcher;
        if (current != null) names.addAll(current.index().materialDefinitions());
        Array<String> result = ArrayFactory.newArray(String.class);
        names.forEach(result::add);
        return result;
    }

    public CompletableFuture<AssetIndex> indexReady() {
        var current = watcher;
        return current == null ? CompletableFuture.completedFuture(new AssetIndex()) : current.ready();
    }

    private void refresh() {
        if (watcher != null) watcher.close();
        watcher = null;
        loaded.clear();
        assets.clearCache();
        watchProject();
    }

    private void watchProject() {
        Path root = config.getCurrentAsset();
        if (root == null || !java.nio.file.Files.isDirectory(root)) return;
        try {
            var current = new AssetWatcher(root);
            watcher = current;
            current.start(changes -> Platform.runLater(() -> {
                if (current != watcher) return;
                for (var change : changes) publish(root, change);
            }));
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Asset monitoring unavailable for " + root, e);
        }
    }

    private void publish(Path root, AssetWatcher.Change change) {
        var path = change.path();
        String name = toAssetPath(root.relativize(path));
        if (change.directory() && change.kind() == AssetWatcher.Kind.DELETED) {
            String prefix = name + "/";
            loaded.keySet().stream().filter(key -> key.startsWith(prefix)).forEach(this::invalidate);
        } else {
            invalidate(name);
        }
        switch (change.kind()) {
            case CREATED -> {
                var created = new CreatedFileEvent();
                created.setFile(path);
                created.setNeedSelect(false);
                created.setDirectory(change.directory());
                events.notify(created);
            }
            case DELETED -> {
                var deleted = new DeletedFileEvent();
                deleted.setFile(path);
                deleted.setDirectory(change.directory());
                events.notify(deleted);
            }
            case CHANGED -> {
                var modified = new FileChangedEvent();
                modified.setFile(path);
                events.notify(modified);
            }
            case RESCAN -> events.notify(new RequestedRefreshAssetEvent());
        }
    }

    private void invalidate(String name) {
        var keys = loaded.remove(name);
        if (keys != null) keys.forEach(assets::deleteFromCache);
    }

    @Override
    public void assetLoaded(AssetKey key) {
        loaded.computeIfAbsent(key.getName(), ignored -> ConcurrentHashMap.newKeySet()).add(key);
    }

    @Override public void assetRequested(AssetKey key) {}
    @Override public void assetDependencyNotFound(AssetKey parent, AssetKey dependency) {}

    public static synchronized void shutdown() {
        if (instance == null) return;
        instance.assets.removeAssetEventListener(instance);
        if (instance.watcher != null) instance.watcher.close();
        instance.watcher = null;
    }
}
