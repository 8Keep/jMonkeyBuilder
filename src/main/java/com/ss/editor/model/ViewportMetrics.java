package com.ss.editor.model;

import java.util.Arrays;

/** One writer on the render thread. Publish a snapshot once per second for FX readers. */
public final class ViewportMetrics {
    public record Sample(double framesPerSecond, double p95Millis, double readbacksPerSecond,
                         double mebibytesPerSecond, boolean asynchronous) {}

    private final long[] intervals = new long[1024];
    private int count;
    private long start;
    private boolean started;
    private long previous;
    private long lastReadbacks;
    private long copied;
    private long bytes;
    private volatile Sample sample;

    public Sample latest() { return sample; }

    public synchronized void reset() {
        started = false;
        previous = 0;
        bytes = 0;
        copied = 0;
        count = 0;
        sample = null;
    }

    public synchronized void frame(long now, long readbacks, int width, int height, boolean asynchronous) {
        if (!started) {
            started = true;
            start = previous = now;
            lastReadbacks = readbacks;
            return;
        }
        intervals[count++] = now - previous;
        previous = now;
        long copies = Math.max(0, readbacks - lastReadbacks);
        copied += copies;
        bytes += copies * 4L * width * height;
        lastReadbacks = readbacks;
        if (now - start < 1_000_000_000L && count < intervals.length) return;
        Arrays.sort(intervals, 0, count);
        double seconds = (now - start) / 1e9;
        sample = new Sample(count / seconds, intervals[(int) Math.ceil(count * .95) - 1] / 1e6,
                copied / seconds, bytes / (1048576.0 * seconds), asynchronous);
        start = now;
        copied = 0;
        count = 0;
        bytes = 0;
    }
}
