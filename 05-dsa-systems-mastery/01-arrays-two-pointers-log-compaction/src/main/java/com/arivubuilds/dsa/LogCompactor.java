package com.arivubuilds.dsa;

import java.util.Objects;
import java.util.function.LongPredicate;

/**
 * Zero-allocation in-place log key compactor and adjacent/ordered deduplicator.
 *
 * <p>Invariant: After processing index {@code readIdx}, elements in {@code [0, writeIdx)}
 * contain all retained records in order, and {@code writeIdx <= readIdx + 1}.
 */
public final class LogCompactor {

    private LogCompactor() {
    }

    /**
     * Compacts sorted or pre-grouped primitive log keys in place by removing adjacent duplicates
     * and filtering out entries that do not satisfy {@code keepPredicate}.
     *
     * @param keys          primitive log key or event-ID buffer mutated in place
     * @param length        number of active elements in {@code keys} to inspect ({@code [0, length)})
     * @param keepPredicate predicate returning {@code true} for entries that should be retained
     * @param clearTail     if {@code true}, zeroes out stale slots in {@code [writeIdx, length)}
     * @return count of compacted active entries in {@code [0, returnValue)}
     */
    public static int compactInPlace(
            long[] keys,
            int length,
            LongPredicate keepPredicate,
            boolean clearTail
    ) {
        Objects.requireNonNull(keys, "keys must not be null");
        Objects.requireNonNull(keepPredicate, "keepPredicate must not be null");
        validateBounds(keys.length, length);

        int writeIdx = 0;
        boolean hasPrevious = false;
        long previousKey = 0L;

        for (int readIdx = 0; readIdx < length; readIdx++) {
            long current = keys[readIdx];
            if (!keepPredicate.test(current)) {
                continue;
            }
            if (hasPrevious && current == previousKey) {
                continue;
            }
            keys[writeIdx++] = current;
            previousKey = current;
            hasPrevious = true;
        }

        if (clearTail) {
            for (int i = writeIdx; i < length; i++) {
                keys[i] = 0L;
            }
        }
        return writeIdx;
    }

    /**
     * Convenience overload that retains all non-zero event IDs and deduplicates adjacent keys
     * while clearing stale tail slots.
     */
    public static int compactActiveEvents(long[] eventIds, int length) {
        return compactInPlace(eventIds, length, id -> id != 0L, true);
    }

    private static void validateBounds(int arrayLength, int length) {
        if (length < 0 || length > arrayLength) {
            throw new IllegalArgumentException(
                    "Invalid length " + length + " for array of capacity " + arrayLength
            );
        }
    }
}