package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KeysetPartitionSearcherTest {

    @Test
    void findsLowerAndUpperBoundsWithDuplicates() {
        long[] keys = {10L, 20L, 20L, 20L, 45L, 80L};

        assertEquals(1, KeysetPartitionSearcher.lowerBound(keys, keys.length, 20L));
        assertEquals(4, KeysetPartitionSearcher.upperBound(keys, keys.length, 20L));

        assertEquals(0, KeysetPartitionSearcher.lowerBound(keys, keys.length, 5L));
        assertEquals(6, KeysetPartitionSearcher.lowerBound(keys, keys.length, 100L));
    }

    @Test
    void resolvesRangePartitionIndicesAccurately() {
        // Partitions start at: p0=[0..99], p1=[100..499], p2=[500..+]
        long[] starts = {0L, 100L, 500L};

        assertEquals(-1, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, -1L));
        assertEquals(0, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, 0L));
        assertEquals(0, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, 99L));
        assertEquals(1, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, 100L));
        assertEquals(1, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, 499L));
        assertEquals(2, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, 500L));
        assertEquals(2, KeysetPartitionSearcher.findPartitionIndex(starts, starts.length, 999L));
    }

    @Test
    void rejectsInvalidBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> KeysetPartitionSearcher.lowerBound(new long[]{1L, 2L}, 3, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> KeysetPartitionSearcher.upperBound(new long[]{1L, 2L}, -1, 1L));
    }
}