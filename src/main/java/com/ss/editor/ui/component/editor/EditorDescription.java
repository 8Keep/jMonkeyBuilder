package com.ss.editor.ui.component.editor;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

/** Stable workspace ID, display label, factory and supported extensions in registration order. */
public record EditorDescription(String id, String name, Supplier<FileEditor> factory, List<String> extensions) {
    public EditorDescription {
        if (id.isBlank() || name.isBlank()) throw new IllegalArgumentException("Missing editor ID or name");
        Objects.requireNonNull(factory);
        if (extensions.isEmpty()) throw new IllegalArgumentException("No extensions for " + id);
        extensions = extensions.stream().map(value -> value.toLowerCase(Locale.ROOT)).distinct().toList();
    }

    public EditorDescription(String id, String name, Supplier<FileEditor> factory, String... extensions) {
        this(id, name, factory, List.of(extensions));
    }

    public FileEditor create() {
        return Objects.requireNonNull(factory.get(), "Missing editor for " + id);
    }
}
