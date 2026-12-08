package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlidingWindowTelemetryLimiterTest {

    @Test
    void enforcesQuotaAndEvictsExpiredEntriesAsWindowSlides() {
        long window = 10_000L;
        SlidingWindowTelemetryLimiter limiter = new SlidingWindowTelemetryLimiter(window, 2, 8);

        var r1 = limiter.tryAcquire(1_000L, 45L);
        var r2 = limiter.tryAcquire(5_000L, 120L);
        var r3 = limiter.tryAcquire(8_000L, 300L);

        assertTrue(r1.allowed());
        assertTrue(r2.allowed());
        assertFalse(r3.allowed());
        assertEquals(2, r3.activeCountInWindow());
        assertEquals(120L, r3.windowMaxMetric());

        var r4 = limiter.tryAcquire(11_001L, 80L);
        assertTrue(r4.allowed());
        assertEquals(2, r4.activeCountInWindow());
        assertEquals(120L, r4.windowMaxMetric());

        assertEquals(0L, limiter.maxMetricAt(50_000L));
    }
}