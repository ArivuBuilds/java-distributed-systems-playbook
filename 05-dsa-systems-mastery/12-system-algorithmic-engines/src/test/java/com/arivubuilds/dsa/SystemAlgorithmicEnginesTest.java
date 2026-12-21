package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SystemAlgorithmicEnginesTest {

    @Test
    void lruEvictsLeastRecentlyUsedEntryAtCapacity() {
        var cache = new SystemAlgorithmicEngines.LruCache<String, String>(2);
        cache.put("k1", "v1");
        cache.put("k2", "v2");
        assertTrue(cache.get("k1").isPresent()); // k1 becomes MRU; k2 becomes LRU

        cache.put("k3", "v3"); // evicts k2
        assertFalse(cache.get("k2").isPresent());
        assertEquals("v1", cache.get("k1").orElseThrow());
        assertEquals("v3", cache.get("k3").orElseThrow());
    }

    @Test
    void lfuEvictsLowestFrequencyAndBreaksTiesByLru() {
        var cache = new SystemAlgorithmicEngines.LfuCache<String, Integer>(2);
        cache.put("hot", 1);
        cache.put("warm", 2);
        cache.get("hot"); // hot freq=2, warm freq=1

        cache.put("new-entry", 3); // evicts warm (freq=1)
        assertFalse(cache.get("warm").isPresent());
        assertEquals(1, cache.get("hot").orElseThrow());
        assertEquals(3, cache.get("new-entry").orElseThrow());
    }

    @Test
    void consistentHashRingPreservesMajorityOfRoutesWhenNodeRemoved() {
        var ring = new SystemAlgorithmicEngines.ConsistentHashRing(64);
        List<String> nodes = List.of("node-a", "node-b", "node-c", "node-d");
        nodes.forEach(ring::addNode);

        List<String> keys = List.of(
                "user:1", "user:2", "user:3", "user:4", "user:5",
                "order:10", "order:20", "order:30", "order:40", "order:50",
                "session:a", "session:b", "session:c", "session:d", "session:e",
                "cart:1", "cart:2", "cart:3", "cart:4", "cart:5"
        );

        Map<String, String> before = new HashMap<>();
        for (String key : keys) {
            before.put(key, ring.routeKey(key).orElseThrow());
        }

        ring.removeNode("node-c");
        int unchanged = 0;
        for (String key : keys) {
            String afterNode = ring.routeKey(key).orElseThrow();
            assertFalse("node-c".equals(afterNode));
            if (afterNode.equals(before.get(key))) {
                unchanged++;
            }
        }

        assertTrue(unchanged >= 10, "Expected majority of keys to stay on existing nodes, got: " + unchanged);
    }
}