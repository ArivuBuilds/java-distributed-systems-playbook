package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SlidingWindowMaxLatencyTrackerTest {

    @Test
    void tracksSlidingWindowMaxAsPeakAgesOut() {
        long window = 1_000L;
        SlidingWindowMaxLatencyTracker tracker = new SlidingWindowMaxLatencyTracker(window, 16);

        tracker.record(100L, 50L);
        tracker.record(200L, 250L);
        tracker.record(400L, 90L);
        tracker.record(900L, 120L);

        assertEquals(250L, tracker.maxLatencyNanos(1_000L));
        assertEquals(120L, tracker.maxLatencyNanos(1_250L));

        assertFalse(tracker.hasActiveSamples(2_500L));
        assertThrows(NoSuchElementException.class, () -> tracker.maxLatencyNanos(2_500L));
    }
}