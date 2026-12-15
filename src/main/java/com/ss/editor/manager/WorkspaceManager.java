package com.ss.editor.manager;

import com.ss.editor.config.EditorConfig;
import com.ss.editor.file.AtomicFiles;
import com.ss.editor.file.AssetTrash;
import com.ss.editor.model.workspace.Workspace;
import com.ss.editor.util.EditorUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/** Private UI state belongs to the user. Opening an asset directory never imports workspace objects. */
public final class WorkspaceManager {
    private static final WorkspaceManager INSTANCE = new WorkspaceManager();
    private static final System.Logger LOG = System.getLogger(WorkspaceManager.class.getName());
    private final Map<Path, Workspace> workspaces = new HashMap<>();

    private WorkspaceManager() {}

    public static WorkspaceManager getInstance() {
        return INSTANCE;
    }

    public synchronized Workspace getCurrentWorkspace() {
        Path folder = EditorConfig.getInstance().getCurrentAsset();
        return folder == null ? null : workspaces.computeIfAbsent(folder, this::load);
    }

    public static AssetTrash trash(Path folder) {
        Path state = stateFile(folder);
        return new AssetTrash(folder, state.resolveSibling(state.getFileName() + ".trash"));
    }

    static Path stateFile(Path folder) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            String normalized = folder.toAbsolutePath().normalize().toString();
            String id = HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
            return Path.of(System.getProperty("user.home"), ".jmonkeybuilder", "workspaces", id + ".bin");
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private Workspace load(Path folder) {
        Path file = stateFile(folder);
        if (Files.isRegularFile(file)) {
            try {
                Workspace workspace = EditorUtil.deserialize(Files.readAllBytes(file));
                return initialize(workspace, folder);
            } catch (IOException | RuntimeException error) {
                LOG.log(System.Logger.Level.WARNING, "Resetting unreadable workspace " + file, error);
            }
        }
        return initialize(new Workspace(), folder);
    }

    private static Workspace initialize(Workspace workspace, Path folder) {
        workspace.notifyRestored();
        workspace.setAssetFolder(folder);
        return workspace;
    }

    public synchronized void clear() {
        workspaces.values().forEach(Workspace::clear);
        save();
    }

    public synchronized void save() {
        workspaces.forEach((folder, workspace) -> {
            Path file = stateFile(folder);
            try {
                Files.createDirectories(file.getParent());
                byte[] bytes = EditorUtil.serialize(workspace);
                AtomicFiles.replace(file, AtomicFiles.Revision.read(file), temporary -> Files.write(temporary, bytes));
            } catch (IOException | RuntimeException error) {
                LOG.log(System.Logger.Level.WARNING, "Cannot save workspace " + file, error);
            }
        });
    }
}
