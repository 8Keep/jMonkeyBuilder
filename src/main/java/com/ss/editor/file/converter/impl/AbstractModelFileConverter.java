package com.ss.editor.file.converter.impl;

import com.jme3.asset.ModelKey;
import com.jme3.util.mikktspace.MikktspaceTangentGenerator;
import com.ss.editor.Editor;
import com.ss.editor.JFXApplication;
import com.ss.editor.annotation.FXThread;
import com.ss.editor.config.EditorConfig;
import com.ss.editor.file.converter.FileConverter;
import com.ss.editor.manager.ExecutorManager;
import com.ss.editor.ui.dialog.converter.ModelConverterDialog;
import com.ss.editor.util.EditorUtil;
import com.ss.rlib.logging.Logger;
import com.ss.rlib.logging.LoggerManager;
import com.ss.rlib.util.FileUtils;
import com.ss.rlib.util.array.Array;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;

/** Collect options on the FX thread and keep the dialog out of the conversion worker. */
public abstract class AbstractModelFileConverter implements FileConverter {
    private static final Logger LOGGER = LoggerManager.getLogger(FileConverter.class);

    protected abstract @NotNull Array<String> getAvailableExtensions();

    @Override @FXThread
    public void convert(@NotNull Path source) {
        convert(source, source.resolveSibling(FileUtils.getNameWithoutExtension(source) + "." + getTargetExtension()));
    }

    @Override @FXThread
    public final void convert(@NotNull Path source, @NotNull Path destination) {
        if (Files.isDirectory(source) || Files.isDirectory(destination)
                || !FileUtils.containsExtensions(getAvailableExtensions().array(), source)) {
            throw new IllegalArgumentException("Invalid model conversion from " + source + " to " + destination);
        }
        var dialog = new ModelConverterDialog(source, destination, options -> convert(source, options));
        dialog.show(JFXApplication.getInstance().getScene().getWindow());
    }

    @FXThread
    private void convert(Path source, ModelConverterDialog dialog) {
        var config = EditorConfig.getInstance();
        var project = Objects.requireNonNull(config.getCurrentAsset(), "No project open");
        var key = new ModelKey(EditorUtil.toAssetPath(project.relativize(source)));
        var assets = Editor.getInstance().getAssetManager();
        var tangents = config.isAutoTangentGenerating();
        var export = new ModelExport(project, dialog.getDestinationFolder(), dialog.getFilename(),
                dialog.isExportMaterials() ? dialog.getMaterialsFolder() : null, dialog.isOverwriteMaterials());
        var scene = JFXApplication.getInstance().getScene();
        var executor = ExecutorManager.getInstance();
        scene.incrementLoading();
        executor.addBackgroundTask(() -> {
            try {
                export.write(assets, () -> {
                    var model = assets.loadAsset(key);
                    if (tangents) MikktspaceTangentGenerator.generate(model);
                    return model;
                });
            } catch (Exception error) {
                EditorUtil.handleException(LOGGER, this, error);
            } finally {
                executor.addFXTask(scene::decrementLoading);
            }
        });
    }
}
