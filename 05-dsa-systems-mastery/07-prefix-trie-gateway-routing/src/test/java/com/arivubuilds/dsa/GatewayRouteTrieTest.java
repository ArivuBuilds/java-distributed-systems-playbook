package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayRouteTrieTest {

    @Test
    void prefersExactStaticAndWildcardOverPrefixFallback() {
        GatewayRouteTrie trie = new GatewayRouteTrie();
        trie.registerRoute("/api/*", "legacy-api-service");
        trie.registerRoute("/api/v2/orders/*", "orders-service");
        trie.registerRoute("/api/v2/orders/health", "orders-health-service");

        var healthMatch = trie.resolve("/api/v2/orders/health/").orElseThrow();
        assertEquals("orders-health-service", healthMatch.upstreamService());
        assertEquals(GatewayRouteTrie.MatchType.EXACT_STATIC, healthMatch.matchType());

        var orderDetailMatch = trie.resolve("/api/v2/orders/98765/items").orElseThrow();
        assertEquals("orders-service", orderDetailMatch.upstreamService());
        assertEquals(GatewayRouteTrie.MatchType.PREFIX_FALLBACK, orderDetailMatch.matchType());

        var otherApiMatch = trie.resolve("/api/v1/billing").orElseThrow();
        assertEquals("legacy-api-service", otherApiMatch.upstreamService());

        assertTrue(trie.resolve("/unmatched/path").isEmpty());
    }
}