package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProbabilisticCacheGuardTest {

    @Test
    void bloomFilterRetainsInsertedKeysAndFiltersMostAbsentKeys() {
        var filter = new ProbabilisticCacheGuard.BloomFilter(1_000, 0.01);
        for (int i = 0; i < 200; i++) {
            filter.add("policy:active:" + i);
        }

        for (int i = 0; i < 200; i++) {
            assertTrue(filter.mightContain("policy:active:" + i));
        }

        int falsePositives = 0;
        int probes = 500;
        for (int i = 0; i < probes; i++) {
            if (filter.mightContain("policy:missing:" + i)) {
                falsePositives++;
            }
        }
        assertTrue(falsePositives < 50, "Expected low false positives on missing probes, got: " + falsePositives);
    }

    @Test
    void countMinSketchNeverUnderestimatesFrequencies() {
        var sketch = new ProbabilisticCacheGuard.CountMinSketch(4, 256);
        sketch.increment("hot-tenant", 15L);
        sketch.increment("hot-tenant", 10L);
        sketch.increment("normal-tenant", 3L);

        assertTrue(sketch.estimate("hot-tenant") >= 25L);
        assertTrue(sketch.estimate("normal-tenant") >= 3L);
        assertEquals(0L, sketch.estimate("unseen-tenant"));
    }

    @Test
    void rejectsInvalidConstructorParameters() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProbabilisticCacheGuard.BloomFilter(0, 0.01));
        assertThrows(IllegalArgumentException.class,
                () -> new ProbabilisticCacheGuard.BloomFilter(100, 1.5));
        assertFalse(new ProbabilisticCacheGuard.BloomFilter(10, 0.01).mightContain("never-added"));
    }
}