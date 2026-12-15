package com.arivubuilds.dsa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Segment-based prefix trie for API gateway route resolution with explicit precedence:
 * exact static segment match &gt; single-segment wildcard ({@code *}) &gt; most specific prefix
 * fallback along the traversed path.
 */
public final class GatewayRouteTrie {

    private static final String WILDCARD = "*";

    private final TrieNode root = new TrieNode();

    public record RouteMatch(String upstreamService, MatchType matchType, int matchedSegments) {
    }

    public enum MatchType {
        EXACT_STATIC,
        WILDCARD_SEGMENT,
        PREFIX_FALLBACK
    }

    private static final class TrieNode {
        final Map<String, TrieNode> staticChildren = new HashMap<>();
        TrieNode wildcardChild;
        String exactRouteTarget;
        String prefixFallbackTarget;
    }

    /**
     * Registers a route pattern (e.g., {@code "/api/v2/orders/*"} or {@code "/api/v2/health"})
     * pointing to {@code upstreamService}. Trailing {@code "/*"} acts as a prefix/subtree route.
     */
    public void registerRoute(String routePattern, String upstreamService) {
        Objects.requireNonNull(routePattern, "routePattern must not be null");
        Objects.requireNonNull(upstreamService, "upstreamService must not be null");
        if (upstreamService.isBlank()) {
            throw new IllegalArgumentException("upstreamService must not be blank");
        }

        List<String> segments = normalizeSegments(routePattern);
        boolean wildcardPrefix = !segments.isEmpty() && WILDCARD.equals(segments.get(segments.size() - 1));
        int effectiveLen = wildcardPrefix ? segments.size() - 1 : segments.size();

        TrieNode current = root;
        for (int i = 0; i < effectiveLen; i++) {
            String seg = segments.get(i);
            if (WILDCARD.equals(seg)) {
                if (current.wildcardChild == null) {
                    current.wildcardChild = new TrieNode();
                }
                current = current.wildcardChild;
            } else {
                current = current.staticChildren.computeIfAbsent(seg, k -> new TrieNode());
            }
        }

        if (wildcardPrefix) {
            current.prefixFallbackTarget = upstreamService;
        } else {
            current.exactRouteTarget = upstreamService;
        }
    }

    /**
     * Resolves the best matching upstream service for {@code requestPath} in {@code O(P)} steps
     * where {@code P} is the number of path segments.
     */
    public Optional<RouteMatch> resolve(String requestPath) {
        Objects.requireNonNull(requestPath, "requestPath must not be null");
        List<String> segments = normalizeSegments(requestPath);

        TrieNode current = root;
        String bestPrefixTarget = root.prefixFallbackTarget;
        int bestPrefixDepth = bestPrefixTarget != null ? 0 : -1;

        for (int i = 0; i < segments.size(); i++) {
            if (current.prefixFallbackTarget != null) {
                bestPrefixTarget = current.prefixFallbackTarget;
                bestPrefixDepth = i;
            }

            String seg = segments.get(i);
            TrieNode nextStatic = current.staticChildren.get(seg);
            if (nextStatic != null) {
                current = nextStatic;
            } else if (current.wildcardChild != null) {
                current = current.wildcardChild;
            } else {
                current = null;
                break;
            }
        }

        if (current != null && current.exactRouteTarget != null) {
            return Optional.of(new RouteMatch(
                    current.exactRouteTarget,
                    MatchType.EXACT_STATIC,
                    segments.size()
            ));
        }
        if (current != null && current.prefixFallbackTarget != null) {
            return Optional.of(new RouteMatch(
                    current.prefixFallbackTarget,
                    MatchType.PREFIX_FALLBACK,
                    segments.size()
            ));
        }
        if (bestPrefixTarget != null) {
            return Optional.of(new RouteMatch(
                    bestPrefixTarget,
                    MatchType.PREFIX_FALLBACK,
                    bestPrefixDepth
            ));
        }
        return Optional.empty();
    }

    private static List<String> normalizeSegments(String path) {
        String[] raw = path.split("/");
        List<String> segments = new ArrayList<>(raw.length);
        for (String part : raw) {
            if (!part.isEmpty() && !".".equals(part)) {
                segments.add(part);
            }
        }
        return segments;
    }
}