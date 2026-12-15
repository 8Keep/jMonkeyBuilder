package com.ss.editor.play;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.jme3.app.SimpleApplication;
import com.jme3.asset.plugins.FileLocator;
import com.jme3.export.binary.BinaryImporter;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.math.ColorRGBA;
import com.jme3.post.FilterPostProcessor;
import com.jme3.system.AppSettings;
import com.ss.editor.extension.loader.SceneLoader;
import com.ss.editor.extension.scene.SceneNode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.util.concurrent.ConcurrentLinkedQueue;

/** The preview owns a fresh jME application, asset cache, renderer and scene graph. */
public final class PlayApplication extends SimpleApplication {
    private final SceneSnapshot snapshot;
    private final ConcurrentLinkedQueue<String> commands = new ConcurrentLinkedQueue<>();
    private boolean frozen;
    private int pendingSteps;
    private boolean announce = true;
    private long frames;

    private PlayApplication(SceneSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    public static void main(String[] args) {
        var app = new PlayApplication(SceneSnapshot.parse(args));
        var settings = new AppSettings(true);
        settings.setTitle("jMonkeyBuilder  •  Play    |    P  Pause    N  Step    Esc  Stop");
        settings.setResolution(960, 600);
        settings.setRenderer(AppSettings.LWJGL_OPENGL32);
        settings.setResizable(true);
        settings.setFrameRate(60);
        if (Boolean.getBoolean("editor.noAudio")) settings.setAudioRenderer(null);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.setPauseOnLostFocus(false);
        app.start();
    }

    @Override public void simpleInitApp() {
        SceneLoader.install(this);
        assetManager.registerLocator(snapshot.project().toString(), FileLocator.class);
        var importer = new BinaryImporter();
        importer.setAssetManager(assetManager);
        SceneNode level;
        try {
            level = (SceneNode) importer.load(snapshot.file().toFile());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        rootNode.attachChild(level);
        level.getAppStates().forEach(state -> {
            state.setSceneNode(level);
            stateManager.attach(state);
        });
        if (!level.getFilters().isEmpty()) {
            var effects = new FilterPostProcessor(assetManager);
            level.getFilters().forEach(filter -> effects.addFilter(filter.get()));
            viewPort.addProcessor(effects);
        }
        snapshot.configure(cam);
        viewPort.setBackgroundColor(new ColorRGBA(.08f, .09f, .12f, 1));
        flyCam.setMoveSpeed(10);
        flyCam.setDragToRotate(true);
        setDisplayFps(false);
        setDisplayStatView(false);
        inputManager.addMapping("pause", new KeyTrigger(KeyInput.KEY_P));
        inputManager.addMapping("step", new KeyTrigger(KeyInput.KEY_N));
        inputManager.addListener((ActionListener) (name, down, tpf) -> {
            if (down) commands.offer(name);
        }, "pause", "step");
        Thread.ofPlatform().daemon().name("play-commands").start(this::listen);
    }

    private void listen() {
        try (var input = new BufferedReader(new InputStreamReader(System.in, UTF_8))) {
            String line;
            while ((line = input.readLine()) != null) {
                if (line.equals("stop")) break;
                commands.offer(line);
            }
        } catch (IOException ignored) {
            // A closed pipe means the editor is gone.
        } finally {
            commands.offer("stop");
        }
    }

    @Override public void update() {
        for (String command; (command = commands.poll()) != null; ) {
            switch (command) {
                case "stop" -> { stop(); return; }
                case "pause" -> { frozen = !frozen; pendingSteps = 0; announce = true; }
                case "step" -> { frozen = true; pendingSteps++; }
            }
        }
        if (frozen && pendingSteps == 0) {
            // Keep input and presentation live without ticking app states or spatial controls.
            timer.update();
            inputManager.update(timer.getTimePerFrame());
            renderManager.render(0, false);
        } else {
            super.update();
            frames++;
            if (pendingSteps > 0) {
                pendingSteps--;
                announce = true;
            }
        }
        if (announce) {
            System.out.println("JMB_PLAY " + (frozen ? "PAUSED " : "RUNNING ") + frames);
            announce = false;
        }
    }

    @Override public void destroy() {
        // jME 3.10 unregisterInput() hides the cursor when drag-to-rotate is set.
        // Keep relative mouse mode off so SDL won't try to grab a disappearing X11 window.
        if (flyCam != null) {
            flyCam.setEnabled(false);
            flyCam.setDragToRotate(false);
        }
        super.destroy();
    }

    @Override public void handleError(String message, Throwable failure) {
        System.err.println(message);
        if (failure != null) failure.printStackTrace();
        System.exit(1);
    }
}
