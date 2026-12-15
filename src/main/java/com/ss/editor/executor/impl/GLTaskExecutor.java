package com.ss.editor.executor.impl;

import com.ss.editor.util.EditorUtil;
import com.ss.rlib.logging.Logger;
import com.ss.rlib.logging.LoggerManager;
import java.util.ArrayDeque;
import java.util.Objects;

/** Tasks submitted during dispatch belong to the next frame, including probe retries. */
public final class GLTaskExecutor {
    private static final Logger LOGGER = LoggerManager.getLogger(GLTaskExecutor.class);
    private static final GLTaskExecutor INSTANCE = new GLTaskExecutor();
    private ArrayDeque<Runnable> pending = new ArrayDeque<>();
    private ArrayDeque<Runnable> current = new ArrayDeque<>();

    private GLTaskExecutor() {}

    public static GLTaskExecutor getInstance() {
        return INSTANCE;
    }

    public synchronized void addToExecute(Runnable task) {
        pending.add(Objects.requireNonNull(task));
    }

    /** Called only on the jME thread. */
    public void dispatch() {
        final ArrayDeque<Runnable> batch;
        synchronized (this) {
            batch = pending;
            pending = current;
            current = batch;
        }
        while (!batch.isEmpty()) {
            try {
                batch.remove().run();
            } catch (Exception e) {
                EditorUtil.handleException(LOGGER, this, e);
            }
        }
    }
}
