package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LockFreeRingBufferTest {

    @Test
    void enforcesPowerOfTwoCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new LockFreeRingBuffer<String>(0));
        assertThrows(IllegalArgumentException.class, () -> new LockFreeRingBuffer<String>(6));
        assertThrows(IllegalArgumentException.class, () -> new LockFreeRingBuffer<String>(-4));
    }

    @Test
    void handlesBackpressureFullEmptyAndMultiLapWrapAround() {
        var ring = new LockFreeRingBuffer<String>(4);
        var barrier = ring.newBarrier();

        assertTrue(ring.tryPoll().isEmpty());
        assertEquals(-1L, barrier.cursor());

        assertTrue(ring.tryPublish("e1"));
        assertTrue(ring.tryPublish("e2"));
        assertTrue(ring.tryPublish("e3"));
        assertTrue(ring.tryPublish("e4"));
        assertEquals(3L, barrier.cursor());

        // Ring full -> backpressure rejects 5th item until consumer advances
        assertFalse(ring.tryPublish("e5-overflow"));
        assertEquals(4L, ring.approximateSize());

        assertEquals("e1", ring.tryPoll().orElseThrow());
        assertEquals("e2", ring.tryPoll().orElseThrow());
        assertTrue(ring.tryPublish("e5"));
        assertTrue(ring.tryPublish("e6"));
        assertFalse(ring.tryPublish("e7-overflow"));

        assertEquals("e3", ring.tryPoll().orElseThrow());
        assertEquals("e4", ring.tryPoll().orElseThrow());
        assertEquals("e5", ring.tryPoll().orElseThrow());
        assertEquals("e6", ring.tryPoll().orElseThrow());
        assertTrue(ring.tryPoll().isEmpty());
        assertEquals(0L, ring.approximateSize());
    }
}