package com.ss.editor.document;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentConfigTest {
    @Test void readsTheBundledDefaults() {
        var settings = DocumentConfig.read(getClass().getResourceAsStream("/config.xml"));
        assertEquals("true", settings.getString("Graphics.enablePBR"));
        assertEquals("false", settings.getString("Dev.debug"));
    }

    @Test void parsesUnicodeAndRejectsAnUnexpectedRoot() {
        var input = """
                <list><set name="display" value="Ångström"/></list>
                """;
        var settings = DocumentConfig.read(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        assertEquals("Ångström", settings.getString("display"));
        assertThrows(IllegalArgumentException.class, () ->
                DocumentConfig.read(new ByteArrayInputStream("<other/>".getBytes(StandardCharsets.UTF_8))));
    }
}
