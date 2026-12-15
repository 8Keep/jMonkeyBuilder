package com.ss.editor.manager;

import com.ss.editor.executor.impl.GLTaskExecutor;
import com.ss.editor.util.EditorUtil;
import com.ss.rlib.logging.Logger;
import com.ss.rlib.logging.LoggerManager;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;

/** Submit work to the thread which owns the corresponding scene graph. */
public final class ExecutorManager {
    private static final Logger LOGGER = LoggerManager.getLogger(ExecutorManager.class);
    private static final ExecutorManager INSTANCE = new ExecutorManager();

    private final ScheduledExecutorService workers = Executors.newScheduledThreadPool(
            Math.clamp(Runtime.getRuntime().availableProcessors(), 2, 8),
            Thread.ofPlatform().daemon().name("editor-worker-", 1).factory());

    private ExecutorManager() {}

    public static ExecutorManager getInstance() {
        return INSTANCE;
    }

    public <T> CompletableFuture<T> supplyAsync(Supplier<T> work) {
        return CompletableFuture.supplyAsync(work, workers);
    }

    public void addBackgroundTask(Runnable task) {
        schedule(task, 0);
    }

    public void schedule(Runnable task, long delayMillis) {
        workers.schedule(() -> run(task), delayMillis, TimeUnit.MILLISECONDS);
    }

    public void addFXTask(Runnable task) {
        Platform.runLater(() -> run(task));
    }

    private void run(Runnable task) {
        try {
            task.run();
        } catch (Exception e) {
            EditorUtil.handleException(LOGGER, this, e);
        }
    }

    public void addEditorThreadTask(Runnable task) {
        GLTaskExecutor.getInstance().addToExecute(task);
    }

    public void shutdown() {
        workers.shutdownNow();
    }
}
