package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ThroughputBufferOptimizerTest {

    @Test
    void computesMaxSustainedCapacityInLinearPass() {
        long[] rates = {10L, 80L, 30L, 60L, 20L, 70L};
        assertEquals(280L, ThroughputBufferOptimizer.maxSustainedCapacity(rates, rates.length));
    }

    @Test
    void handlesOverflowSafelyWithoutWrapping() {
        long[] rates = {Long.MAX_VALUE, Long.MAX_VALUE};
        assertEquals(Long.MAX_VALUE, ThroughputBufferOptimizer.maxSustainedCapacity(rates, 2));
    }

    @Test
    void countsPairsWithinBudgetOnSortedCapacities() {
        long[] sorted = {10L, 20L, 35L, 50L, 80L};
        // Pairs <= 70: (10,20)=30, (10,35)=45, (10,50)=60, (20,35)=55, (20,50)=70 -> 5 pairs
        assertEquals(5L, ThroughputBufferOptimizer.countPairsWithinBudget(sorted, sorted.length, 70L));
    }

    @Test
    void rejectsNegativeRatesOrInvalidLengths() {
        assertThrows(IllegalArgumentException.class,
                () -> ThroughputBufferOptimizer.maxSustainedCapacity(new long[]{-1L, 5L}, 2));
        assertThrows(IllegalArgumentException.class,
                () -> ThroughputBufferOptimizer.maxSustainedCapacity(new long[]{1L, 5L}, 3));
    }
}