package com.arivubuilds.dsa;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Compact probabilistic structures for cache penetration guarding (Bloom filter sized from
 * expected capacity and false-positive probability) and heavy-hitter frequency estimation
 * (Count-Min Sketch with bounded {@code long} counters).
 */
public final class ProbabilisticCacheGuard {

    private ProbabilisticCacheGuard() {
    }

    /**
     * Space-efficient Bloom filter using double hashing over a {@code long[]} bit array.
     */
    public static final class BloomFilter {
        private final long[] words;
        private final int bitCount;
        private final int hashCount;
        private long insertedCount;

        public BloomFilter(int expectedInsertions, double falsePositiveRate) {
            if (expectedInsertions <= 0) {
                throw new IllegalArgumentException(
                        "expectedInsertions must be positive, got: " + expectedInsertions
                );
            }
            if (!(falsePositiveRate > 0.0 && falsePositiveRate < 1.0)) {
                throw new IllegalArgumentException(
                        "falsePositiveRate must be in (0.0, 1.0), got: " + falsePositiveRate
                );
            }

            double ln2 = Math.log(2.0);
            long optimalBits = (long) Math.ceil(-(expectedInsertions * Math.log(falsePositiveRate)) / (ln2 * ln2));
            this.bitCount = (int) Math.max(64L, Math.min(Integer.MAX_VALUE - 64L, optimalBits));
            int optimalHashes = (int) Math.round(((double) this.bitCount / expectedInsertions) * ln2);
            this.hashCount = Math.max(1, Math.min(16, optimalHashes));
            this.words = new long[(this.bitCount + 63) >>> 6];
        }

        public synchronized void add(String key) {
            Objects.requireNonNull(key, "key must not be null");
            byte[] utf8 = key.getBytes(StandardCharsets.UTF_8);
            long h1 = splitMix64(fnv1a64(utf8));
            long h2 = splitMix64(h1 ^ 0x9E3779B97F4A7C15L) | 1L;

            for (int i = 0; i < hashCount; i++) {
                long combined = h1 + i * h2;
                int bitIndex = (int) (Math.floorMod(combined, bitCount));
                words[bitIndex >>> 6] |= (1L << (bitIndex & 63));
            }
            insertedCount++;
        }

        /**
         * Returns {@code false} if {@code key} is guaranteed absent; {@code true} if it may be
         * present (subject to configured false-positive rate).
         */
        public synchronized boolean mightContain(String key) {
            Objects.requireNonNull(key, "key must not be null");
            byte[] utf8 = key.getBytes(StandardCharsets.UTF_8);
            long h1 = splitMix64(fnv1a64(utf8));
            long h2 = splitMix64(h1 ^ 0x9E3779B97F4A7C15L) | 1L;

            for (int i = 0; i < hashCount; i++) {
                long combined = h1 + i * h2;
                int bitIndex = (int) (Math.floorMod(combined, bitCount));
                if ((words[bitIndex >>> 6] & (1L << (bitIndex & 63))) == 0L) {
                    return false;
                }
            }
            return true;
        }

        public int bitCount() {
            return bitCount;
        }

        public int hashCount() {
            return hashCount;
        }

        public synchronized long insertedCount() {
            return insertedCount;
        }
    }

    /**
     * Count-Min Sketch estimating item frequency across {@code depth} hash rows and {@code width}
     * buckets. Guarantees {@code estimate(key) >= actualCount(key)} (never underestimates).
     */
    public static final class CountMinSketch {
        private final int depth;
        private final int width;
        private final long[][] table;

        public CountMinSketch(int depth, int width) {
            if (depth <= 0) {
                throw new IllegalArgumentException("depth must be positive, got: " + depth);
            }
            if (width <= 0) {
                throw new IllegalArgumentException("width must be positive, got: " + width);
            }
            this.depth = depth;
            this.width = width;
            this.table = new long[depth][width];
        }

        public synchronized long increment(String key, long delta) {
            Objects.requireNonNull(key, "key must not be null");
            if (delta < 0L) {
                throw new IllegalArgumentException("delta must be non-negative, got: " + delta);
            }

            byte[] utf8 = key.getBytes(StandardCharsets.UTF_8);
            long baseHash = splitMix64(fnv1a64(utf8));
            long minAfter = Long.MAX_VALUE;

            for (int row = 0; row < depth; row++) {
                long rowSeed = splitMix64(baseHash + row * 0xBF58476D1CE4E5B9L);
                int col = (int) Math.floorMod(rowSeed, width);
                long updated = safeAdd(table[row][col], delta);
                table[row][col] = updated;
                if (updated < minAfter) {
                    minAfter = updated;
                }
            }
            return minAfter == Long.MAX_VALUE ? 0L : minAfter;
        }

        public synchronized long estimate(String key) {
            Objects.requireNonNull(key, "key must not be null");
            byte[] utf8 = key.getBytes(StandardCharsets.UTF_8);
            long baseHash = splitMix64(fnv1a64(utf8));
            long minEstimate = Long.MAX_VALUE;

            for (int row = 0; row < depth; row++) {
                long rowSeed = splitMix64(baseHash + row * 0xBF58476D1CE4E5B9L);
                int col = (int) Math.floorMod(rowSeed, width);
                if (table[row][col] < minEstimate) {
                    minEstimate = table[row][col];
                }
            }
            return minEstimate == Long.MAX_VALUE ? 0L : minEstimate;
        }

        public int depth() {
            return depth;
        }

        public int width() {
            return width;
        }
    }

    private static long fnv1a64(byte[] data) {
        long hash = 0xcbf29ce484222325L;
        for (byte b : data) {
            hash ^= (b & 0xFFL);
            hash *= 0x100000001b3L;
        }
        return hash;
    }

    private static long splitMix64(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    private static long safeAdd(long a, long b) {
        if (b > 0L && a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        return a + b;
    }
}