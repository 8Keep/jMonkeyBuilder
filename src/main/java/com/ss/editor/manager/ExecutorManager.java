package com.ss.editor.manager;

import com.ss.editor.executor.impl.GLTaskExecutor;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;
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

    /**
     * Serialize live jME objects between frames, after earlier edits. The FX caller must know
     * the result before marking a document clean or closing it. Only queueing times out.
     * Once export starts the staging file must remain alive until the writer has finished.
     */
    public <T> T captureForSave(Callable<T> export) throws IOException {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("Save must start on FX");
        var start = new CompletableFuture<Void>();
        var finished = start.orTimeout(10, TimeUnit.SECONDS).thenApply(ignored -> {
            try {
                return export.call();
            } catch (Exception failure) {
                throw new CompletionException(failure);
            }
        });
        addEditorThreadTask(() -> start.complete(null));
        try {
            return finished.join();
        } catch (CompletionException failure) {
            if (failure.getCause() instanceof IOException io) throw io;
            throw new IOException("Could not capture the document on the render thread", failure.getCause());
        }
    }

    public void shutdown() {
        workers.shutdownNow();
    }
}
