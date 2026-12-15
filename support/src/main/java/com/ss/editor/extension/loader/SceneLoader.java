package com.ss.editor.extension.loader;

import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.jme3.asset.AssetInfo;
import com.jme3.asset.AssetLoader;
import com.jme3.asset.AssetManager;
import com.jme3.export.binary.BinaryImporter;
import java.io.IOException;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;

/** Loads binary scenes and their linked models. */
public final class SceneLoader implements AssetLoader {
    private static volatile Application application;

    public static void install(@NotNull Application app) {
        register(app.getAssetManager());
        application = app;
    }

    /** Detached previews have their own asset manager and leave the editor's application untouched. */
    public static void register(@NotNull AssetManager assets) {
        assets.unregisterLoader(BinaryImporter.class);
        assets.registerLoader(SceneLoader.class, "j3o", "j3f", "j3s");
    }

    @NotNull
    public static AssetManager tryToGetAssetManager() {
        return Objects.requireNonNull(application).getAssetManager();
    }

    @NotNull
    public static AppStateManager tryToGetStateManager() {
        return Objects.requireNonNull(application).getStateManager();
    }

    @Override
    public Object load(@NotNull AssetInfo asset) throws IOException {
        // jME reuses the loader within a thread. Reading an AssetLinkNode can enter this
        // method again before its parent finishes resolving the rest of its object IDs.
        var importer = new BinaryImporter();
        importer.setAssetManager(asset.getManager());
        try (var stream = asset.openStream()) {
            return importer.load(stream);
        }
    }
}
