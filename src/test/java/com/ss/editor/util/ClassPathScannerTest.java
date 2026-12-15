package com.ss.editor.util;

import com.ss.rlib.classpath.impl.ClassPathScannerImpl;
import com.ss.rlib.util.array.ArrayFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class ClassPathScannerTest {
    @TempDir Path temp;

    @ParameterizedTest
    @ValueSource(ints = {0, 131072})
    void aNestedJarDoesNotConsumeItsParentOrSkipFollowingResources(int size) throws IOException {
        var child = new ByteArrayOutputStream();
        try (var jar = new JarOutputStream(child)) {
            jar.putNextEntry(new JarEntry("textures/水.png"));
            jar.write(new byte[size]);
        }
        var file = temp.resolve("container.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(file))) {
            jar.putNextEntry(new JarEntry("first.txt"));
            jar.putNextEntry(new JarEntry("lib/nested.jar"));
            jar.write(child.toByteArray());
            jar.putNextEntry(new JarEntry("last.txt"));
        }
        var scanner = new ClassPathScannerImpl() {
            @Override protected String[] getPaths() { return new String[]{file.toString()}; }
        };
        scanner.scanning(path -> true);
        var resources = ArrayFactory.<String>newArray(String.class);
        scanner.getAllResources(resources);
        assertArrayEquals(new String[]{"first.txt", "textures/水.png", "last.txt"}, resources.toArray());
    }
}
