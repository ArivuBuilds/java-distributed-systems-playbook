package com.arivubuilds.dsa;

import java.util.Objects;

/**
 * Thread-safe sliding-window rate limiter and rolling peak/max telemetry tracker backed by a
 * fixed-capacity primitive circular buffer over {@code [nowNanos - windowNanos, nowNanos]}.
 */
public final class SlidingWindowTelemetryLimiter {

    private final long windowNanos;
    private final int maxEventsPerWindow;
    private final long[] timestampsNanos;
    private final long[] metricValues;

    private int head;
    private int tail;
    private int size;

    public SlidingWindowTelemetryLimiter(long windowNanos, int maxEventsPerWindow, int bufferCapacity) {
        if (windowNanos <= 0L) {
            throw new IllegalArgumentException("windowNanos must be positive");
        }
        if (maxEventsPerWindow <= 0) {
            throw new IllegalArgumentException("maxEventsPerWindow must be positive");
        }
        if (bufferCapacity <= 0) {
            throw new IllegalArgumentException("bufferCapacity must be positive");
        }
        this.windowNanos = windowNanos;
        this.maxEventsPerWindow = maxEventsPerWindow;
        this.timestampsNanos = new long[bufferCapacity];
        this.metricValues = new long[bufferCapacity];
    }

    public record AdmissionResult(boolean allowed, int activeCountInWindow, long windowMaxMetric) {
    }

    public synchronized AdmissionResult tryAcquire(long timestampNanos, long metricValue) {
        evictExpired(timestampNanos);

        if (size >= maxEventsPerWindow || size >= timestampsNanos.length) {
            return new AdmissionResult(false, size, currentMaxLocked());
        }

        timestampsNanos[tail] = timestampNanos;
        metricValues[tail] = metricValue;
        tail = (tail + 1) % timestampsNanos.length;
        size++;

        return new AdmissionResult(true, size, currentMaxLocked());
    }

    public synchronized long maxMetricAt(long nowNanos) {
        evictExpired(nowNanos);
        return currentMaxLocked();
    }

    private void evictExpired(long nowNanos) {
        long cutoff = nowNanos - windowNanos;
        while (size > 0 && timestampsNanos[head] < cutoff) {
            head = (head + 1) % timestampsNanos.length;
            size--;
        }
    }

    private long currentMaxLocked() {
        long max = 0L;
        int idx = head;
        for (int i = 0; i < size; i++) {
            if (metricValues[idx] > max) {
                max = metricValues[idx];
            }
            idx = (idx + 1) % metricValues.length;
        }
        return max;
    }

    public static SlidingWindowTelemetryLimiter forMillis(
            long windowMillis,
            int maxEventsPerWindow,
            int bufferCapacity
    ) {
        return new SlidingWindowTelemetryLimiter(
                Objects.requireNonNull(windowMillis) * 1_000_000L,
                maxEventsPerWindow,
                bufferCapacity
        );
    }
}