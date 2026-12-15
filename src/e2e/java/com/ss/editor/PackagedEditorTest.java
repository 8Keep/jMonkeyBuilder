package com.ss.editor;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Only test classes travel with the child. All product code, resources and libraries come from installDist. */
class PackagedEditorTest {
    @TempDir Path home;
    private final Path reports = Path.of(System.getProperty("editor.reports"));

    @Test void editingPlaybackAndDocumentConflicts() throws Exception {
        launch("workflows", "EditorSmoke", "-Deditor.requirePbo=true", "-Deditor.playSmoke=true");
    }

    @Test void saveRestartAndReopenWithNativeInput() throws Exception {
        launch("create", "SessionSmoke", "-Deditor.create=true");
        launch("reopen", "SessionSmoke", "-Deditor.syncReadback=true");
    }

    private void launch(String run, String entryPoint, String... options) throws Exception {
        var dist = Path.of(System.getProperty("editor.dist"));
        Path dir = Files.createDirectories(reports.resolve(run));
        var log = dir.resolve("editor.log");
        String executable = File.separatorChar == '\\' ? "java.exe" : "java";
        var args = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", executable).toString(),
                "-javaagent:" + System.getProperty("editor.agent") + "=includes=com.ss.*:tonegod.*,"
                        + "destfile=" + System.getProperty("editor.coverage") + ",append=true,sessionid=" + run,
                "--enable-native-access=javafx.graphics,ALL-UNNAMED",
                "--module-path", dist.resolve("javafx").toString(), "--add-modules", "javafx.controls,javafx.swing",
                "-cp", System.getProperty("editor.testClasses") + File.pathSeparator + dist.resolve("lib/*"),
                "-Duser.home=" + home, "-Djava.util.prefs.userRoot=" + home, "-Djava.io.tmpdir=" + home,
                "-Dprism.order=sw", "-Deditor.screenshot=" + dir.resolve("editor.png")));
        args.addAll(List.of(options));
        args.add("com.ss.editor." + entryPoint);
        Process editor = new ProcessBuilder(args).directory(home.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        try {
            assertTrue(editor.waitFor(95, TimeUnit.SECONDS), () -> "Editor timed out\n" + tail(log));
            assertEquals(0, editor.exitValue(), () -> "Editor failed\n" + tail(log));
            assertTrue(Files.readString(log).contains("EDITOR_TEST_COMPLETE"), () -> "Premature exit\n" + tail(log));
            assertTrue(Files.size(dir.resolve("editor.png")) > 0);
        } finally {
            if (editor.isAlive()) {
                editor.descendants().forEach(ProcessHandle::destroyForcibly);
                editor.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
            }
        }
    }

    private static String tail(Path log) {
        try {
            String content = Files.readString(log);
            return log + "\n" + content.substring(Math.max(0, content.length() - 5000));
        } catch (IOException failure) {
            return failure.toString();
        }
    }
}
