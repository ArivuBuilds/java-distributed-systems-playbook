package com.arivubuilds.dsa;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

public final class StorageEngineIndexComparison {

    private StorageEngineIndexComparison() {
    }

    public record KeyValue(String key, String value) {
        public KeyValue {
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(value, "value must not be null");
        }
    }

    public record RecordEntry(String key, String value, boolean tombstone, long sequence) {
        public RecordEntry {
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(value, "value must not be null");
        }

        public long byteSize() {
            return key.getBytes(StandardCharsets.UTF_8).length
                    + value.getBytes(StandardCharsets.UTF_8).length
                    + 16L;
        }
    }

    public record AmplificationReport(
            long logicalInputBytes,
            long physicalWrittenBytes,
            long liveBytes,
            double writeAmplification,
            double spaceAmplification,
            long totalReadProbes,
            long pointLookups
    ) {
    }

    private record SortedRun(int level, List<RecordEntry> sortedEntries) {
        long totalBytes() {
            long sum = 0L;
            for (RecordEntry e : sortedEntries) {
                sum += e.byteSize();
            }
            return sum;
        }
    }

    public static final class LsmLeveledStore {
        private final int memTableFlushThresholdEntries;
        private final int levelSizeMultiplier;
        private final int maxLevels;
        private final NavigableMap<String, RecordEntry> memTable = new TreeMap<>();
        private final List<List<SortedRun>> levels;

        private long nextSequence = 1L;
        private long logicalInputBytes = 0L;
        private long physicalWrittenBytes = 0L;
        private long pointLookups = 0L;
        private long totalReadProbes = 0L;

        public LsmLeveledStore(int memTableFlushThresholdEntries, int levelSizeMultiplier, int maxLevels) {
            if (memTableFlushThresholdEntries <= 0) {
                throw new IllegalArgumentException("memTableFlushThresholdEntries must be positive");
            }
            if (levelSizeMultiplier < 2) {
                throw new IllegalArgumentException("levelSizeMultiplier must be >= 2");
            }
            if (maxLevels <= 0) {
                throw new IllegalArgumentException("maxLevels must be positive");
            }
            this.memTableFlushThresholdEntries = memTableFlushThresholdEntries;
            this.levelSizeMultiplier = levelSizeMultiplier;
            this.maxLevels = maxLevels;
            this.levels = new ArrayList<>(maxLevels);
            for (int i = 0; i < maxLevels; i++) {
                this.levels.add(new ArrayList<>());
            }
        }

        public synchronized void put(String key, String value) {
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(value, "value must not be null");
            writeEntry(new RecordEntry(key, value, false, nextSequence++));
        }

        public synchronized void delete(String key) {
            Objects.requireNonNull(key, "key must not be null");
            writeEntry(new RecordEntry(key, "", true, nextSequence++));
        }

        private void writeEntry(RecordEntry entry) {
            logicalInputBytes += entry.byteSize();
            memTable.put(entry.key(), entry);
            if (memTable.size() >= memTableFlushThresholdEntries) {
                flushMemTable();
            }
        }

        public synchronized void flushMemTable() {
            if (memTable.isEmpty()) {
                return;
            }
            List<RecordEntry> flushed = new ArrayList<>(memTable.values());
            memTable.clear();

            SortedRun run = new SortedRun(0, flushed);
            physicalWrittenBytes += run.totalBytes();
            levels.get(0).add(run);

            compactIfNeeded(0);
        }

        private void compactIfNeeded(int level) {
            if (level >= maxLevels - 1) {
                return;
            }
            long budgetBytes = (long) memTableFlushThresholdEntries * 64L
                    * (long) Math.pow(levelSizeMultiplier, level + 1L);
            long currentBytes = levelBytes(level);
            if (currentBytes <= budgetBytes && levels.get(level).size() <= levelSizeMultiplier) {
                return;
            }

            List<RecordEntry> mergedInputs = new ArrayList<>();
            for (SortedRun run : levels.get(level)) {
                mergedInputs.addAll(run.sortedEntries());
            }
            levels.get(level).clear();

            List<SortedRun> targetRuns = levels.get(level + 1);
            for (SortedRun targetRun : targetRuns) {
                mergedInputs.addAll(targetRun.sortedEntries());
            }
            targetRuns.clear();

            mergedInputs.sort(Comparator.comparing(RecordEntry::key)
                    .thenComparing(Comparator.comparingLong(RecordEntry::sequence).reversed()));

            List<RecordEntry> compacted = new ArrayList<>();
            String lastKey = null;
            for (RecordEntry entry : mergedInputs) {
                if (!entry.key().equals(lastKey)) {
                    lastKey = entry.key();
                    if (!entry.tombstone()) {
                        compacted.add(entry);
                    }
                }
            }

            if (!compacted.isEmpty()) {
                SortedRun compactedRun = new SortedRun(level + 1, compacted);
                physicalWrittenBytes += compactedRun.totalBytes();
                targetRuns.add(compactedRun);
            }

            compactIfNeeded(level + 1);
        }

        public synchronized Optional<String> get(String key) {
            Objects.requireNonNull(key, "key must not be null");
            pointLookups++;

            totalReadProbes++;
            RecordEntry memHit = memTable.get(key);
            if (memHit != null) {
                return memHit.tombstone() ? Optional.empty() : Optional.of(memHit.value());
            }

            for (int lvl = 0; lvl < maxLevels; lvl++) {
                for (SortedRun run : levels.get(lvl)) {
                    totalReadProbes++;
                    RecordEntry found = binarySearch(run.sortedEntries(), key);
                    if (found != null) {
                        return found.tombstone() ? Optional.empty() : Optional.of(found.value());
                    }
                }
            }
            return Optional.empty();
        }

        public synchronized List<KeyValue> rangeScan(String startInclusive, String endExclusive) {
            Objects.requireNonNull(startInclusive, "startInclusive must not be null");
            Objects.requireNonNull(endExclusive, "endExclusive must not be null");

            NavigableMap<String, RecordEntry> mergedByKey = new TreeMap<>();
            for (int lvl = maxLevels - 1; lvl >= 0; lvl--) {
                for (SortedRun run : levels.get(lvl)) {
                    for (RecordEntry e : run.sortedEntries()) {
                        if (e.key().compareTo(startInclusive) >= 0 && e.key().compareTo(endExclusive) < 0) {
                            mergeNewest(mergedByKey, e);
                        }
                    }
                }
            }
            for (RecordEntry e : memTable.values()) {
                if (e.key().compareTo(startInclusive) >= 0 && e.key().compareTo(endExclusive) < 0) {
                    mergeNewest(mergedByKey, e);
                }
            }
            return extractLiveEntries(mergedByKey);
        }

        private List<KeyValue> allLiveEntries() {
            NavigableMap<String, RecordEntry> mergedByKey = new TreeMap<>();
            for (int lvl = maxLevels - 1; lvl >= 0; lvl--) {
                for (SortedRun run : levels.get(lvl)) {
                    for (RecordEntry e : run.sortedEntries()) {
                        mergeNewest(mergedByKey, e);
                    }
                }
            }
            for (RecordEntry e : memTable.values()) {
                mergeNewest(mergedByKey, e);
            }
            return extractLiveEntries(mergedByKey);
        }

        private static void mergeNewest(NavigableMap<String, RecordEntry> mergedByKey, RecordEntry candidate) {
            RecordEntry existing = mergedByKey.get(candidate.key());
            if (existing == null || candidate.sequence() > existing.sequence()) {
                mergedByKey.put(candidate.key(), candidate);
            }
        }

        private static List<KeyValue> extractLiveEntries(NavigableMap<String, RecordEntry> mergedByKey) {
            List<KeyValue> out = new ArrayList<>();
            for (RecordEntry entry : mergedByKey.values()) {
                if (!entry.tombstone()) {
                    out.add(new KeyValue(entry.key(), entry.value()));
                }
            }
            return out;
        }

        private static RecordEntry binarySearch(List<RecordEntry> sorted, String key) {
            int low = 0;
            int high = sorted.size() - 1;
            while (low <= high) {
                int mid = low + ((high - low) >>> 1);
                int cmp = sorted.get(mid).key().compareTo(key);
                if (cmp == 0) {
                    return sorted.get(mid);
                } else if (cmp < 0) {
                    low = mid + 1;
                } else {
                    high = mid - 1;
                }
            }
            return null;
        }

        private long levelBytes(int level) {
            long bytes = 0L;
            for (SortedRun run : levels.get(level)) {
                bytes += run.totalBytes();
            }
            return bytes;
        }

        private long totalStoredBytes() {
            long bytes = 0L;
            for (RecordEntry e : memTable.values()) {
                bytes += e.byteSize();
            }
            for (int i = 0; i < maxLevels; i++) {
                bytes += levelBytes(i);
            }
            return bytes;
        }

        public synchronized AmplificationReport amplificationReport() {
            long liveBytes = 0L;
            for (KeyValue kv : allLiveEntries()) {
                liveBytes += kv.key().getBytes(StandardCharsets.UTF_8).length
                        + kv.value().getBytes(StandardCharsets.UTF_8).length
                        + 16L;
            }
            double writeAmp = logicalInputBytes == 0L ? 0.0 : (double) physicalWrittenBytes / logicalInputBytes;
            double spaceAmp = liveBytes == 0L ? 1.0 : (double) totalStoredBytes() / liveBytes;
            return new AmplificationReport(
                    logicalInputBytes,
                    physicalWrittenBytes,
                    liveBytes,
                    writeAmp,
                    spaceAmp,
                    totalReadProbes,
                    pointLookups
            );
        }
    }

    public static final class PageOrderedIndex {
        private final int pageCapacity;
        private final NavigableMap<String, String> entries = new TreeMap<>();
        private long logicalInputBytes = 0L;
        private long physicalWrittenBytes = 0L;
        private long pageSplits = 0L;
        private long pointLookups = 0L;
        private long totalReadProbes = 0L;

        public PageOrderedIndex(int pageCapacity) {
            if (pageCapacity <= 0) {
                throw new IllegalArgumentException("pageCapacity must be positive");
            }
            this.pageCapacity = pageCapacity;
        }

        public synchronized void put(String key, String value) {
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(value, "value must not be null");
            long entryBytes = key.getBytes(StandardCharsets.UTF_8).length
                    + value.getBytes(StandardCharsets.UTF_8).length
                    + 16L;
            logicalInputBytes += entryBytes;

            boolean existed = entries.containsKey(key);
            entries.put(key, value);
            physicalWrittenBytes += entryBytes;
            if (!existed && entries.size() > pageCapacity && (entries.size() % pageCapacity) == 1) {
                pageSplits++;
                physicalWrittenBytes += entryBytes;
            }
        }

        public synchronized Optional<String> get(String key) {
            Objects.requireNonNull(key, "key must not be null");
            pointLookups++;
            totalReadProbes++;
            return Optional.ofNullable(entries.get(key));
        }

        public synchronized List<KeyValue> rangeScan(String startInclusive, String endExclusive) {
            List<KeyValue> out = new ArrayList<>();
            for (var e : entries.subMap(startInclusive, true, endExclusive, false).entrySet()) {
                out.add(new KeyValue(e.getKey(), e.getValue()));
            }
            return out;
        }

        public synchronized long pageSplits() {
            return pageSplits;
        }

        public synchronized AmplificationReport amplificationReport() {
            long liveBytes = 0L;
            for (var e : entries.entrySet()) {
                liveBytes += e.getKey().getBytes(StandardCharsets.UTF_8).length
                        + e.getValue().getBytes(StandardCharsets.UTF_8).length
                        + 16L;
            }
            double writeAmp = logicalInputBytes == 0L ? 0.0 : (double) physicalWrittenBytes / logicalInputBytes;
            double spaceAmp = liveBytes == 0L ? 1.0 : (double) liveBytes / liveBytes;
            return new AmplificationReport(
                    logicalInputBytes,
                    physicalWrittenBytes,
                    liveBytes,
                    writeAmp,
                    spaceAmp,
                    totalReadProbes,
                    pointLookups
            );
        }
    }
}