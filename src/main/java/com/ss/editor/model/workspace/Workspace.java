package com.ss.editor.model.workspace;

import com.ss.editor.ui.component.editor.state.EditorState;
import java.io.Serial;
import java.io.Serializable;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.ss.editor.util.EditorUtil.toAssetPath;

/** Per-project UI preferences. All persistent keys are relative to the selected asset folder. */
public final class Workspace implements Serializable {
    @Serial private static final long serialVersionUID = 4L;

    private transient Path assetFolder;
    private final List<String> expandedFolders = new ArrayList<>();
    private final Map<String, String> openedFiles = new LinkedHashMap<>();
    private final Map<String, EditorState> states = new HashMap<>();
    private String currentEditedFile;

    public void setAssetFolder(Path root) {
        assetFolder = root;
    }

    public Path getAssetFolder() {
        return assetFolder;
    }

    private String key(Path path) {
        return toAssetPath(assetFolder.relativize(path));
    }

    public synchronized String getCurrentEditedFile() {
        return currentEditedFile;
    }

    public synchronized void updateCurrentEditedFile(Path file) {
        currentEditedFile = file == null ? null : key(file);
    }

    public synchronized List<Path> getExpandedAbsoluteFolders() {
        return expandedFolders.stream().map(assetFolder::resolve).toList();
    }

    public synchronized void updateExpandedFolders(List<Path> folders) {
        expandedFolders.clear();
        folders.forEach(folder -> expandedFolders.add(key(folder)));
    }

    /** A path may have been reused for a different type of document. */
    @SuppressWarnings("unchecked")
    public synchronized <T extends EditorState> T getEditorState(Path file, T defaults) {
        String path = key(file);
        var saved = states.get(path);
        if (saved != null && saved.getClass() == defaults.getClass()) return (T) saved;
        states.put(path, defaults);
        return defaults;
    }

    /** A move applies to closed documents too. Watcher deletes can also mean a rename or a replace. */
    public synchronized void relocate(Path from, Path to) {
        if (from.equals(to)) return;
        relocateKeys(states, from, to);
        relocateKeys(openedFiles, from, to);
        if (currentEditedFile != null) currentEditedFile = relocateKey(currentEditedFile, from, to);
        expandedFolders.replaceAll(name -> relocateKey(name, from, to));
    }

    private <T> void relocateKeys(Map<String, T> entries, Path from, Path to) {
        var moved = new LinkedHashMap<String, T>();
        entries.forEach((name, value) -> moved.put(relocateKey(name, from, to), value));
        entries.clear();
        entries.putAll(moved);
    }

    private String relocateKey(String name, Path from, Path to) {
        Path file = assetFolder.resolve(name);
        return file.startsWith(from) ? key(to.resolve(from.relativize(file))) : name;
    }

    public synchronized Map<String, String> getOpenedFiles() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(openedFiles));
    }

    public synchronized void addOpenedFile(Path file, String editorId) {
        openedFiles.put(key(file), editorId);
    }

    public synchronized void removeOpenedFile(Path file) {
        openedFiles.remove(key(file));
    }

    public synchronized void clear() {
        openedFiles.clear();
        currentEditedFile = null;
    }
}
