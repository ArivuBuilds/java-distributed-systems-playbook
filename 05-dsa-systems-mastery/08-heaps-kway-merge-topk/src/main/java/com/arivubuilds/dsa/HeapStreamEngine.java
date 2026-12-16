package com.arivubuilds.dsa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Heap-backed algorithms for deterministic {@code K}-way sorted log merging and bounded
 * Top-{@code K} telemetry tracking.
 */
public final class HeapStreamEngine {

    private HeapStreamEngine() {
    }

    public record LogEntry(long timestampNanos, int streamId, long sequenceId, String payload) {
        public LogEntry {
            Objects.requireNonNull(payload, "payload must not be null");
        }
    }

    public record TelemetrySample(String metricKey, long value) {
        public TelemetrySample {
            Objects.requireNonNull(metricKey, "metricKey must not be null");
        }
    }

    private record StreamCursor(int streamIndex, int elementIndex, LogEntry entry) {
    }

    private static final Comparator<LogEntry> LOG_ORDER = Comparator
            .comparingLong(LogEntry::timestampNanos)
            .thenComparingInt(LogEntry::streamId)
            .thenComparingLong(LogEntry::sequenceId)
            .thenComparing(LogEntry::payload);

    /**
     * Merges {@code K} pre-sorted log streams deterministically in {@code O(N log K)} time and
     * {@code O(K)} heap space.
     */
    public static List<LogEntry> mergeSortedStreams(List<List<LogEntry>> streams) {
        Objects.requireNonNull(streams, "streams must not be null");
        if (streams.isEmpty()) {
            return List.of();
        }

        PriorityQueue<StreamCursor> minHeap = new PriorityQueue<>(
                Math.max(1, streams.size()),
                (a, b) -> LOG_ORDER.compare(a.entry(), b.entry())
        );

        int totalSize = 0;
        for (int s = 0; s < streams.size(); s++) {
            List<LogEntry> stream = Objects.requireNonNull(streams.get(s), "stream must not be null");
            totalSize += stream.size();
            if (!stream.isEmpty()) {
                minHeap.offer(new StreamCursor(s, 0, stream.get(0)));
            }
        }

        List<LogEntry> merged = new ArrayList<>(totalSize);
        while (!minHeap.isEmpty()) {
            StreamCursor current = minHeap.poll();
            merged.add(current.entry());

            List<LogEntry> sourceStream = streams.get(current.streamIndex());
            int nextIndex = current.elementIndex() + 1;
            if (nextIndex < sourceStream.size()) {
                minHeap.offer(new StreamCursor(current.streamIndex(), nextIndex, sourceStream.get(nextIndex)));
            }
        }
        return merged;
    }

    /**
     * Returns the Top-{@code topK} highest-valued telemetry samples in descending order using a
     * min-heap capped at {@code topK} elements ({@code O(N log topK)} time, {@code O(topK)} space).
     */
    public static List<TelemetrySample> topKSamples(Iterable<TelemetrySample> samples, int topK) {
        Objects.requireNonNull(samples, "samples must not be null");
        if (topK < 0) {
            throw new IllegalArgumentException("topK must be non-negative, got: " + topK);
        }
        if (topK == 0) {
            return List.of();
        }

        PriorityQueue<TelemetrySample> minHeap = new PriorityQueue<>(
                topK,
                Comparator.comparingLong(TelemetrySample::value)
                        .thenComparing(TelemetrySample::metricKey, Comparator.reverseOrder())
        );

        for (TelemetrySample sample : samples) {
            Objects.requireNonNull(sample, "sample must not be null");
            if (minHeap.size() < topK) {
                minHeap.offer(sample);
            } else if (minHeap.peek() != null && sample.value() > minHeap.peek().value()) {
                minHeap.poll();
                minHeap.offer(sample);
            }
        }

        List<TelemetrySample> result = new ArrayList<>(minHeap.size());
        while (!minHeap.isEmpty()) {
            result.add(minHeap.poll());
        }
        result.sort(Comparator.comparingLong(TelemetrySample::value).reversed()
                .thenComparing(TelemetrySample::metricKey));
        return result;
    }
}