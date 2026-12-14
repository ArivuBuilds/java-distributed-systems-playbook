package com.arivubuilds.dsa;

import java.util.Objects;

/**
 * Overflow-safe {@code O(log N)} binary search helpers for keyset pagination seeks and range
 * partition lookups over sorted primitive {@code long[]} arrays.
 */
public final class KeysetPartitionSearcher {

    private KeysetPartitionSearcher() {
    }

    /**
     * Returns the smallest index in {@code [0, length)} where {@code sortedKeys[idx] >= targetKey},
     * or {@code length} if all elements in {@code [0, length)} are strictly less than {@code targetKey}.
     */
    public static int lowerBound(long[] sortedKeys, int length, long targetKey) {
        Objects.requireNonNull(sortedKeys, "sortedKeys must not be null");
        validateBounds(sortedKeys.length, length);

        int low = 0;
        int high = length;
        while (low < high) {
            int mid = low + ((high - low) >>> 1);
            if (sortedKeys[mid] < targetKey) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }

    /**
     * Returns the smallest index in {@code [0, length)} where {@code sortedKeys[idx] > targetKey},
     * or {@code length} if no element is strictly greater than {@code targetKey}.
     */
    public static int upperBound(long[] sortedKeys, int length, long targetKey) {
        Objects.requireNonNull(sortedKeys, "sortedKeys must not be null");
        validateBounds(sortedKeys.length, length);

        int low = 0;
        int high = length;
        while (low < high) {
            int mid = low + ((high - low) >>> 1);
            if (sortedKeys[mid] <= targetKey) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }

    /**
     * Resolves the partition index for {@code key} given {@code partitionStartKeys} of length
     * {@code partitionCount}, where partition {@code p} starts at {@code partitionStartKeys[p]}
     * (inclusive) and runs until {@code partitionStartKeys[p + 1]} (exclusive).
     *
     * @return partition index in {@code [0, partitionCount)}, or {@code -1} if {@code key} precedes
     * the first partition start key
     */
    public static int findPartitionIndex(long[] partitionStartKeys, int partitionCount, long key) {
        Objects.requireNonNull(partitionStartKeys, "partitionStartKeys must not be null");
        validateBounds(partitionStartKeys.length, partitionCount);
        if (partitionCount == 0 || key < partitionStartKeys[0]) {
            return -1;
        }
        int nextUpper = upperBound(partitionStartKeys, partitionCount, key);
        return nextUpper - 1;
    }

    private static void validateBounds(int arrayLength, int length) {
        if (length < 0 || length > arrayLength) {
            throw new IllegalArgumentException(
                    "Invalid length " + length + " for array of capacity " + arrayLength
            );
        }
    }
}