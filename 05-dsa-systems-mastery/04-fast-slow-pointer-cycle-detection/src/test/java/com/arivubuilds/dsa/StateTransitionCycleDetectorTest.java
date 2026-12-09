package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateTransitionCycleDetectorTest {

    @Test
    void detectsAcyclicChainTerminatingAtEndState() {
        int[] transitions = {1, 2, -1};
        var result = StateTransitionCycleDetector.detectCycle(transitions, 0, 100);

        assertFalse(result.hasCycle());
        assertEquals(-1, result.entryState());
    }

    @Test
    void detectsCycleAndFindsExactEntryState() {
        int[] transitions = {1, 2, 3, 1};
        var result = StateTransitionCycleDetector.detectCycle(transitions, 0, 100);

        assertTrue(result.hasCycle());
        assertEquals(1, result.entryState());
    }
}