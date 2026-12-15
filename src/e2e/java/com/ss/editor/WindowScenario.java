package com.ss.editor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javax.imageio.ImageIO;

/** One real editor lifecycle per JVM. Wait on observable state and retain the window on failure. */
abstract class WindowScenario extends JFXApplication {
    private static volatile Throwable uncaught;
    private boolean complete;

    static void run(Class<? extends WindowScenario> scenario) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            uncaught = error;
            error.printStackTrace();
            Platform.exit();
        });
        Application.launch(scenario);
        WindowScenario app = (WindowScenario) getInstance();
        if (uncaught != null) throw new AssertionError("Uncaught error", uncaught);
        if (app == null || app.getFailure() != null || !app.complete) {
            throw new AssertionError("Editor exited before verification", app == null ? null : app.getFailure());
        }
        System.out.println("EDITOR_TEST_COMPLETE");
    }

    @Override final void engineReady() {
        super.engineReady();
        if (getFailure() != null) return;
        try {
            prepareProject();
            new AnimationTimer() {
                private final long deadline = System.nanoTime() + Duration.ofSeconds(65).toNanos();

                @Override public void handle(long now) {
                    try {
                        if (System.nanoTime() > deadline) throw new AssertionError("Timed out during " + step());
                        if (!checkFrame()) return;
                        stop();
                        complete = true;
                        Platform.exit();
                    } catch (Throwable error) {
                        stop();
                        fail("Failure during " + step(), error);
                    }
                }
            }.start();
        } catch (Throwable error) {
            fail("Could not open test project", error);
        }
    }

    @Override void fail(String message, Throwable error) {
        if (Platform.isFxApplicationThread() && getScene() != null) {
            try {
                screenshot(Path.of(System.getProperty("editor.screenshot")).resolveSibling("failure.png"));
            } catch (Exception secondary) {
                secondary.printStackTrace();
            }
        }
        super.fail(message, error);
    }

    final void screenshot(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        ImageIO.write(SwingFXUtils.fromFXImage(getScene().snapshot(null), null), "png", path.toFile());
    }

    abstract void prepareProject() throws Exception;
    abstract String step();
    abstract boolean checkFrame() throws Exception;
}
