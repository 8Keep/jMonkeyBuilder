package com.ss.editor.ui.component.editor;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.jupiter.api.Test;

class EditorRegistryTest {
    @Test
    void defaultSpecificEditorPrecedesFallbackRegardlessOfCase() {
        var text = new EditorDescription("text", "Text", () -> fail(), "*");
        var shader = new EditorDescription("shader", "Shader", () -> fail(), "vert", "VERT", "frag");
        var registry = new EditorRegistry(text, shader);
        assertEquals(List.of(shader, text), registry.available(Path.of("MyShader.VERT")));
        assertEquals(List.of(text), registry.available(Path.of("README")));
        assertSame(shader, registry.getDescription("shader"));
        assertThrows(IllegalArgumentException.class, () -> new EditorRegistry(text, text));
    }

    @Test
    void supportedLocalesCanResolveEveryDefaultMessage() {
        var keys = ResourceBundle.getBundle("messages.messages", Locale.ROOT).keySet();
        for (var locale : List.of(Locale.GERMAN, Locale.of("ru"))) {
            var bundle = ResourceBundle.getBundle("messages.messages", locale);
            assertEquals(locale, bundle.getLocale());
            for (var key : keys) assertNotNull(bundle.getString(key), key);
        }
    }
}
