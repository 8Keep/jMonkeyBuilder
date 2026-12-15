package com.ss.editor.ui.component.editor;

import com.ss.editor.ui.component.editor.impl.*;
import com.ss.editor.ui.component.editor.impl.material.MaterialFileEditor;
import com.ss.editor.ui.component.editor.impl.model.ModelFileEditor;
import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;
import java.nio.file.Path;
import java.util.*;

/** The first format-specific registration is the default. Universal editors appear last. */
public final class EditorRegistry {
    public static final String ALL_FORMATS = "*";
    private final Map<String, EditorDescription> byId = new HashMap<>();
    private final Map<String, List<EditorDescription>> byExtension = new HashMap<>();

    private static final class BuiltIns {
        static final EditorRegistry INSTANCE = new EditorRegistry(
                MaterialFileEditor.DESCRIPTION, ModelFileEditor.DESCRIPTION, ImageViewerEditor.DESCRIPTION,
                GLSLFileEditor.DESCRIPTION, MaterialDefinitionFileEditor.DESCRIPTION,
                AudioViewerEditor.DESCRIPTION, SceneFileEditor.DESCRIPTION, TextFileEditor.DESCRIPTION);
    }

    public static EditorRegistry getInstance() { return BuiltIns.INSTANCE; }

    public EditorRegistry(EditorDescription... editors) {
        for (var editor : editors) {
            if (byId.putIfAbsent(editor.id(), editor) != null) {
                throw new IllegalArgumentException("Duplicate editor ID " + editor.id());
            }
            for (String extension : editor.extensions()) {
                byExtension.computeIfAbsent(extension, ignored -> new ArrayList<>()).add(editor);
            }
        }
    }

    public EditorDescription getDescription(String id) { return byId.get(id); }

    public List<EditorDescription> available(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        var options = new LinkedHashSet<>(byExtension.getOrDefault(extension, List.of()));
        options.addAll(byExtension.getOrDefault(ALL_FORMATS, List.of()));
        return List.copyOf(options);
    }
}
