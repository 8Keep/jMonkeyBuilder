package com.ss.editor.play;

import com.ss.editor.manager.ClasspathManager;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Owns one child process and its snapshot. Lifecycle methods and state listeners run on FX. */
public final class PlaySession implements AutoCloseable {
    public enum State { STOPPED, STARTING, RUNNING, PAUSED, STOPPING, FAILED }

    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(State.STOPPED);
    private Process process;
    private PrintWriter input;
    private long frame;

    public ReadOnlyObjectProperty<State> stateProperty() { return state.getReadOnlyProperty(); }
    public State state() { return state.get(); }
    public long frame() { return frame; }
    public boolean active() { return process != null; }

    public void start(SceneSnapshot snapshot) throws IOException {
        try {
            if (active()) throw new IllegalStateException("A preview is already running");
            var builder = new ProcessBuilder(command(snapshot)).redirectErrorStream(true);
            // A preview need not inhibit the desktop. Releasing the inhibitor can stall SDL_DestroyWindow on X11.
            builder.environment().putIfAbsent("SDL_VIDEO_ALLOW_SCREENSAVER", "1");
            process = builder.start();
        } catch (IOException | RuntimeException ex) {
            snapshot.close();
            throw ex;
        }
        var child = process;
        frame = 0;
        input = new PrintWriter(child.getOutputStream(), true);
        state.set(State.STARTING);
        Thread.ofPlatform().name("play-log").daemon().start(() -> monitor(child, snapshot));
    }

    private static List<String> command(SceneSnapshot snapshot) throws IOException {
        String os = System.getProperty("os.name");
        String executable = os.startsWith("Windows") ? "java.exe" : "java";
        var args = new ArrayList<String>();
        args.add(Path.of(System.getProperty("java.home"), "bin", executable).toString());
        if (os.startsWith("Mac")) args.add("-XstartOnFirstThread");
        args.add("--enable-native-access=ALL-UNNAMED");
        if (Boolean.getBoolean("editor.noAudio")) args.add("-Deditor.noAudio=true");
        var modules = System.getProperty("jdk.module.path");
        if (modules != null) args.addAll(List.of("--module-path", modules, "--add-modules", "javafx.controls,javafx.swing"));
        var classpath = new StringBuilder(System.getProperty("java.class.path"));
        var additional = ClasspathManager.getInstance().getAdditionalCL();
        if (additional != null) {
            for (var url : additional.getURLs()) {
                try {
                    classpath.append(File.pathSeparator).append(Path.of(url.toURI()));
                } catch (URISyntaxException error) {
                    throw new IOException("Invalid additional classpath", error);
                }
            }
        }
        args.addAll(List.of("-cp", classpath.toString(), PlayApplication.class.getName()));
        args.addAll(snapshot.arguments());
        return args;
    }

    private void monitor(Process child, SceneSnapshot snapshot) {
        try (var output = child.inputReader()) {
            String line;
            while ((line = output.readLine()) != null) {
                if (line.matches("JMB_PLAY (RUNNING|PAUSED) [0-9]+")) {
                    String[] fields = line.split(" ");
                    Platform.runLater(() -> {
                        if (process != child || state() == State.STOPPING) return;
                        frame = Long.parseLong(fields[2]);
                        state.set(State.valueOf(fields[1]));
                    });
                } else System.out.println("[Play] " + line);
            }
        } catch (IOException error) {
            System.err.println("Preview output closed. " + error.getMessage());
        }
        child.onExit().thenAccept(exited -> {
            try {
                snapshot.close();
            } catch (IOException error) {
                System.err.println("Cannot remove preview snapshot. " + error.getMessage());
            }
            Platform.runLater(() -> {
                if (process != child) return;
                input.close();
                input = null;
                process = null;
                if (exited.exitValue() != 0) System.err.println("Play exited with status " + exited.exitValue());
                state.set(exited.exitValue() == 0 ? State.STOPPED : State.FAILED);
            });
        });
    }

    public boolean canPause() {
        return state() == State.RUNNING || state() == State.PAUSED;
    }

    public void togglePause() {
        if (canPause()) input.println("pause");
    }

    public void step() {
        if (state() == State.PAUSED) input.println("step");
    }

    @Override public void close() {
        if (process == null || state() == State.STOPPING) return;
        var child = process;
        state.set(State.STOPPING);
        input.println("stop");
        // The command reader also accepts EOF. Release it before waiting for the child JVM.
        input.close();
        child.onExit().orTimeout(4, TimeUnit.SECONDS).exceptionally(error -> {
            if (child.isAlive()) child.destroyForcibly();
            return child;
        });
    }
}
