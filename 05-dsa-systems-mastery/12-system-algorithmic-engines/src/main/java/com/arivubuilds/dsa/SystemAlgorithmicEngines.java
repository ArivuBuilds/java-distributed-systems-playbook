package com.arivubuilds.dsa;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Core system algorithmic engines: {@code O(1)} LRU cache, {@code O(1)} LFU cache with LRU
 * tie-breaking, and a virtual-node consistent hash ring for distributed key routing.
 */
public final class SystemAlgorithmicEngines {

    private SystemAlgorithmicEngines() {
    }

    /**
     * Bounded {@code O(1)} Least Recently Used (LRU) cache backed by an access-ordered
     * {@link LinkedHashMap}.
     */
    public static final class LruCache<K, V> {
        private final int capacity;
        private final Map<K, V> entries;

        public LruCache(int capacity) {
            if (capacity <= 0) {
                throw new IllegalArgumentException("capacity must be positive, got: " + capacity);
            }
            this.capacity = capacity;
            this.entries = new LinkedHashMap<>(capacity, 0.75f, true);
        }

        public synchronized Optional<V> get(K key) {
            Objects.requireNonNull(key, "key must not be null");
            return Optional.ofNullable(entries.get(key));
        }

        public synchronized void put(K key, V value) {
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(value, "value must not be null");

            if (entries.containsKey(key)) {
                entries.put(key, value);
                return;
            }
            if (entries.size() >= capacity) {
                K eldestKey = entries.keySet().iterator().next();
                entries.remove(eldestKey);
            }
            entries.put(key, value);
        }

        public synchronized int size() {
            return entries.size();
        }
    }

    /**
     * Bounded {@code O(1)} Least Frequently Used (LFU) cache breaking frequency ties by least
     * recent usage within the lowest frequency bucket.
     */
    public static final class LfuCache<K, V> {
        private final int capacity;
        private int minFrequency;
        private final Map<K, Entry<K, V>> byKey = new HashMap<>();
        private final Map<Integer, DoublyLinkedBucket<K, V>> byFrequency = new HashMap<>();

        private static final class Entry<K, V> {
            final K key;
            V value;
            int frequency = 1;
            Entry<K, V> prev;
            Entry<K, V> next;

            Entry(K key, V value) {
                this.key = key;
                this.value = value;
            }
        }

        private static final class DoublyLinkedBucket<K, V> {
            Entry<K, V> head; // most recently used in this frequency
            Entry<K, V> tail; // least recently used in this frequency
            int size;

            void addFirst(Entry<K, V> node) {
                node.prev = null;
                node.next = head;
                if (head != null) {
                    head.prev = node;
                }
                head = node;
                if (tail == null) {
                    tail = node;
                }
                size++;
            }

            void remove(Entry<K, V> node) {
                if (node.prev != null) {
                    node.prev.next = node.next;
                } else {
                    head = node.next;
                }
                if (node.next != null) {
                    node.next.prev = node.prev;
                } else {
                    tail = node.prev;
                }
                node.prev = null;
                node.next = null;
                size--;
            }

            Entry<K, V> removeLast() {
                if (tail == null) {
                    return null;
                }
                Entry<K, V> victim = tail;
                remove(victim);
                return victim;
            }

            boolean isEmpty() {
                return size == 0;
            }
        }

        public LfuCache(int capacity) {
            if (capacity <= 0) {
                throw new IllegalArgumentException("capacity must be positive, got: " + capacity);
            }
            this.capacity = capacity;
        }

        public synchronized Optional<V> get(K key) {
            Objects.requireNonNull(key, "key must not be null");
            Entry<K, V> entry = byKey.get(key);
            if (entry == null) {
                return Optional.empty();
            }
            touch(entry);
            return Optional.of(entry.value);
        }

        public synchronized void put(K key, V value) {
            Objects.requireNonNull(key, "key must not be null");
            Objects.requireNonNull(value, "value must not be null");

            Entry<K, V> existing = byKey.get(key);
            if (existing != null) {
                existing.value = value;
                touch(existing);
                return;
            }

            if (byKey.size() >= capacity) {
                DoublyLinkedBucket<K, V> minBucket = byFrequency.get(minFrequency);
                if (minBucket != null) {
                    Entry<K, V> evicted = minBucket.removeLast();
                    if (evicted != null) {
                        byKey.remove(evicted.key);
                    }
                }
            }

            Entry<K, V> fresh = new Entry<>(key, value);
            byKey.put(key, fresh);
            byFrequency.computeIfAbsent(1, f -> new DoublyLinkedBucket<>()).addFirst(fresh);
            minFrequency = 1;
        }

        private void touch(Entry<K, V> entry) {
            int oldFreq = entry.frequency;
            DoublyLinkedBucket<K, V> oldBucket = byFrequency.get(oldFreq);
            oldBucket.remove(entry);
            if (oldFreq == minFrequency && oldBucket.isEmpty()) {
                minFrequency++;
            }

            entry.frequency = oldFreq + 1;
            byFrequency.computeIfAbsent(entry.frequency, f -> new DoublyLinkedBucket<>()).addFirst(entry);
        }

        public synchronized int size() {
            return byKey.size();
        }
    }

    /**
     * Consistent hash ring supporting virtual nodes per physical node and clockwise key lookup.
     */
    public static final class ConsistentHashRing {
        private final int virtualNodesPerNode;
        private final NavigableMap<Long, String> ring = new TreeMap<>();

        public ConsistentHashRing(int virtualNodesPerNode) {
            if (virtualNodesPerNode <= 0) {
                throw new IllegalArgumentException(
                        "virtualNodesPerNode must be positive, got: " + virtualNodesPerNode
                );
            }
            this.virtualNodesPerNode = virtualNodesPerNode;
        }

        public synchronized void addNode(String nodeId) {
            Objects.requireNonNull(nodeId, "nodeId must not be null");
            if (nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId must not be blank");
            }
            for (int v = 0; v < virtualNodesPerNode; v++) {
                long hash = hash64(nodeId + "#vnode-" + v);
                ring.put(hash, nodeId);
            }
        }

        public synchronized void removeNode(String nodeId) {
            Objects.requireNonNull(nodeId, "nodeId must not be null");
            for (int v = 0; v < virtualNodesPerNode; v++) {
                long hash = hash64(nodeId + "#vnode-" + v);
                String owner = ring.get(hash);
                if (nodeId.equals(owner)) {
                    ring.remove(hash);
                }
            }
        }

        public synchronized Optional<String> routeKey(String key) {
            Objects.requireNonNull(key, "key must not be null");
            if (ring.isEmpty()) {
                return Optional.empty();
            }
            long hash = hash64(key);
            Map.Entry<Long, String> entry = ring.ceilingEntry(hash);
            if (entry == null) {
                entry = ring.firstEntry();
            }
            return Optional.of(entry.getValue());
        }

        public synchronized int virtualNodeCount() {
            return ring.size();
        }

        private static long hash64(String input) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
                long value = 0L;
                for (int i = 0; i < 8; i++) {
                    value = (value << 8) | (bytes[i] & 0xFFL);
                }
                return value;
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 unavailable", e);
            }
        }
    }
}