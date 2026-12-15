package com.ss.editor.util;

import com.ss.editor.ui.component.log.OutputStreamWrapper;
import com.ss.rlib.io.impl.ReuseBytesOutputStream;
import com.ss.rlib.util.StringUtils;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Utf8Test {
    private static final String TEXT = "café / 水 🐒";

    @Test void hashesUseEveryUtf8ByteAndRetainLeadingZeros() {
        assertEquals("e80ce9b0059623663b807d00b1991252", StringUtils.toMD5(TEXT));
        assertEquals("0cc175b9c0f1b6a831c399e269772661", StringUtils.toMD5("a"));
    }

    @Test void logPreservesCharactersSplitAcrossWritesAndForwardsOriginalBytes() {
        var display = new StringBuilder();
        var console = new ByteArrayOutputStream();
        var bytes = TEXT.getBytes(StandardCharsets.UTF_8);
        try (var log = new OutputStreamWrapper(console, display::append)) {
            log.write(bytes, 0, 4);
            log.flush();
            for (int i = 4; i < bytes.length; i++) log.write(bytes[i]);
            log.print(TEXT.repeat(1000));
        }
        var expected = TEXT.repeat(1001);
        assertEquals(expected.getBytes(StandardCharsets.UTF_8).length, console.size());
        assertEquals(expected, console.toString(StandardCharsets.UTF_8));
        assertEquals(expected, display.toString());
    }

    @Test void reusableStreamsDecodeUtf8() throws Exception {
        var out = new ReuseBytesOutputStream();
        out.write(TEXT.getBytes(StandardCharsets.UTF_8));
        assertEquals(TEXT, out.toString());
    }
}
