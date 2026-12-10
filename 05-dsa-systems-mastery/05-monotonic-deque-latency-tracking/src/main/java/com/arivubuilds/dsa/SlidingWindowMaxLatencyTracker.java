package com.arivubuilds.dsa;

import java.util.NoSuchElementException;

/**
 * {@code O(1)} amortized sliding-window maximum latency tracker backed by primitive arrays and a
 * monotonic decreasing deque of candidate sample indices over {@code [nowNanos - windowNanos, nowNanos]}.
 */
public final class SlidingWindowMaxLatencyTracker {

    private final long windowNanos;
    private final long[] sampleTimestampsNanos;
    private final long[] sampleLatenciesNanos;
    private final int[] monotonicDequeIndices;

    private int writeCursor;
    private int recordedCount;
    private int dequeHead;
    private int dequeTail;
    private int dequeSize;

    public SlidingWindowMaxLatencyTracker(long windowNanos, int ringCapacity) {
        if (windowNanos <= 0L) {
            throw new IllegalArgumentException("windowNanos must be positive");
        }
        if (ringCapacity <= 0) {
            throw new IllegalArgumentException("ringCapacity must be positive");
        }
        this.windowNanos = windowNanos;
        this.sampleTimestampsNanos = new long[ringCapacity];
        this.sampleLatenciesNanos = new long[ringCapacity];
        this.monotonicDequeIndices = new int[ringCapacity];
    }

    public void record(long timestampNanos, long latencyNanos) {
        if (latencyNanos < 0L) {
            throw new IllegalArgumentException("latencyNanos must be non-negative");
        }

        int idx = writeCursor;
        sampleTimestampsNanos[idx] = timestampNanos;
        sampleLatenciesNanos[idx] = latencyNanos;

        writeCursor = (writeCursor + 1) % sampleTimestampsNanos.length;
        recordedCount++;

        evictExpiredHead(timestampNanos);

        while (dequeSize > 0 && sampleLatenciesNanos[tailIndex()] <= latencyNanos) {
            dequeTail = (dequeTail - 1 + monotonicDequeIndices.length) % monotonicDequeIndices.length;
            dequeSize--;
        }

        if (dequeSize == monotonicDequeIndices.length) {
            dequeHead = (dequeHead + 1) % monotonicDequeIndices.length;
            dequeSize--;
        }

        monotonicDequeIndices[dequeTail] = idx;
        dequeTail = (dequeTail + 1) % monotonicDequeIndices.length;
        dequeSize++;
    }

    public long maxLatencyNanos(long nowNanos) {
        evictExpiredHead(nowNanos);
        if (dequeSize == 0) {
            throw new NoSuchElementException("No active latency samples in the current window");
        }
        return sampleLatenciesNanos[monotonicDequeIndices[dequeHead]];
    }

    public boolean hasActiveSamples(long nowNanos) {
        evictExpiredHead(nowNanos);
        return dequeSize > 0;
    }

    public long totalRecordedSamples() {
        return recordedCount;
    }

    private void evictExpiredHead(long nowNanos) {
        long cutoff = nowNanos - windowNanos;
        while (dequeSize > 0 && sampleTimestampsNanos[monotonicDequeIndices[dequeHead]] < cutoff) {
            dequeHead = (dequeHead + 1) % monotonicDequeIndices.length;
            dequeSize--;
        }
    }

    private int tailIndex() {
        return (dequeTail - 1 + monotonicDequeIndices.length) % monotonicDequeIndices.length;
    }
}