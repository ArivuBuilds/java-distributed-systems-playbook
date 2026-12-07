package com.arivubuilds.dsa;

import java.util.Objects;

/**
 * Two-pointer capacity and throughput optimization helpers using primitive arrays and overflow-safe
 * {@code long} arithmetic.
 */
public final class ThroughputBufferOptimizer {

    private ThroughputBufferOptimizer() {
    }

    public static long maxSustainedCapacity(long[] rates, int length) {
        Objects.requireNonNull(rates, "rates must not be null");
        if (length < 0 || length > rates.length) {
            throw new IllegalArgumentException("Invalid length: " + length);
        }
        if (length < 2) {
            return 0L;
        }

        int left = 0;
        int right = length - 1;
        long best = 0L;

        while (left < right) {
            long leftRate = requireNonNegative(rates[left], "rate");
            long rightRate = requireNonNegative(rates[right], "rate");

            long span = (long) right - left;
            long minBound = Math.min(leftRate, rightRate);
            long candidate = safeMultiply(minBound, span);
            if (candidate > best) {
                best = candidate;
            }

            if (leftRate < rightRate) {
                left++;
            } else {
                right--;
            }
        }
        return best;
    }

    public static long countPairsWithinBudget(long[] sortedCapacities, int length, long maxBudget) {
        Objects.requireNonNull(sortedCapacities, "sortedCapacities must not be null");
        if (length < 0 || length > sortedCapacities.length) {
            throw new IllegalArgumentException("Invalid length: " + length);
        }
        if (maxBudget < 0L || length < 2) {
            return 0L;
        }

        int left = 0;
        int right = length - 1;
        long pairs = 0L;

        while (left < right) {
            long sum = safeAdd(sortedCapacities[left], sortedCapacities[right]);
            if (sum <= maxBudget) {
                pairs += (long) right - left;
                left++;
            } else {
                right--;
            }
        }
        return pairs;
    }

    private static long requireNonNegative(long value, String name) {
        if (value < 0L) {
            throw new IllegalArgumentException(name + " must be non-negative, got: " + value);
        }
        return value;
    }

    private static long safeMultiply(long a, long b) {
        if (a == 0L || b == 0L) {
            return 0L;
        }
        if (a > Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        return a * b;
    }

    private static long safeAdd(long a, long b) {
        if (b > 0L && a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        if (b < 0L && a < Long.MIN_VALUE - b) {
            return Long.MIN_VALUE;
        }
        return a + b;
    }
}