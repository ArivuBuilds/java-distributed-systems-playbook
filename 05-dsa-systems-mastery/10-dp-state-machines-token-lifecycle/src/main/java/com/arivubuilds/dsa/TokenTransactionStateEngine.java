package com.arivubuilds.dsa;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * Guarded transaction lifecycle state machine, overflow-safe token bucket replenisher, and
 * dynamic programming minimum-cost multi-stage path evaluator.
 */
public final class TokenTransactionStateEngine {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private static final Map<TxState, Map<TxEvent, TxState>> TRANSITIONS = buildTransitions();

    private TokenTransactionStateEngine() {
    }

    public enum TxState {
        PENDING,
        AUTHORIZED,
        SETTLED,
        CANCELLED,
        FAILED
    }

    public enum TxEvent {
        AUTHORIZE,
        SETTLE,
        CANCEL,
        FAIL
    }

    public record TransitionResult(
            boolean accepted,
            TxState previousState,
            TxState currentState,
            String reason
    ) {
    }

    public record TokenBucketState(
            long burstCapacityTokens,
            double refillTokensPerSecond,
            long availableTokens,
            long lastUpdatedNanos
    ) {
        public TokenBucketState {
            if (burstCapacityTokens < 0L) {
                throw new IllegalArgumentException("burstCapacityTokens must be non-negative");
            }
            if (!Double.isFinite(refillTokensPerSecond) || refillTokensPerSecond < 0.0) {
                throw new IllegalArgumentException("refillTokensPerSecond must be finite and non-negative");
            }
            if (availableTokens < 0L || availableTokens > burstCapacityTokens) {
                throw new IllegalArgumentException("availableTokens out of [0, burstCapacityTokens]");
            }
        }
    }

    public record TokenConsumeResult(
            boolean permitted,
            long remainingTokens,
            long updatedAtNanos
    ) {
    }

    private static Map<TxState, Map<TxEvent, TxState>> buildTransitions() {
        Map<TxState, Map<TxEvent, TxState>> map = new EnumMap<>(TxState.class);

        EnumMap<TxEvent, TxState> pending = new EnumMap<>(TxEvent.class);
        pending.put(TxEvent.AUTHORIZE, TxState.AUTHORIZED);
        pending.put(TxEvent.CANCEL, TxState.CANCELLED);
        pending.put(TxEvent.FAIL, TxState.FAILED);

        EnumMap<TxEvent, TxState> authorized = new EnumMap<>(TxEvent.class);
        authorized.put(TxEvent.SETTLE, TxState.SETTLED);
        authorized.put(TxEvent.CANCEL, TxState.CANCELLED);
        authorized.put(TxEvent.FAIL, TxState.FAILED);

        map.put(TxState.PENDING, pending);
        map.put(TxState.AUTHORIZED, authorized);
        map.put(TxState.SETTLED, new EnumMap<>(TxEvent.class));
        map.put(TxState.CANCELLED, new EnumMap<>(TxEvent.class));
        map.put(TxState.FAILED, new EnumMap<>(TxEvent.class));
        return map;
    }

    /**
     * Evaluates a transaction state transition under strict allowed-edge invariants.
     */
    public static TransitionResult transition(TxState currentState, TxEvent event) {
        Objects.requireNonNull(currentState, "currentState must not be null");
        Objects.requireNonNull(event, "event must not be null");

        Map<TxEvent, TxState> allowed = TRANSITIONS.getOrDefault(currentState, Map.of());
        TxState next = allowed.get(event);
        if (next == null) {
            return new TransitionResult(
                    false,
                    currentState,
                    currentState,
                    "Disallowed transition: " + currentState + " + " + event
            );
        }
        return new TransitionResult(true, currentState, next, "OK");
    }

    /**
     * Replenishes tokens up to {@code burstCapacityTokens} using elapsed time in nanoseconds and
     * attempts to consume {@code requestedTokens}.
     */
    public static TokenConsumeResult replenishAndConsume(
            TokenBucketState bucket,
            long nowNanos,
            long requestedTokens
    ) {
        Objects.requireNonNull(bucket, "bucket must not be null");
        if (requestedTokens <= 0L) {
            throw new IllegalArgumentException("requestedTokens must be positive");
        }

        long updatedTime = Math.max(bucket.lastUpdatedNanos(), nowNanos);
        long elapsedNanos = Math.max(0L, nowNanos - bucket.lastUpdatedNanos());

        long replenished = bucket.availableTokens();
        if (elapsedNanos > 0L && bucket.refillTokensPerSecond() > 0.0) {
            BigInteger accrued = BigInteger.valueOf(elapsedNanos)
                    .multiply(BigInteger.valueOf(Math.round(bucket.refillTokensPerSecond() * 1_000_000.0)))
                    .divide(BigInteger.valueOf(NANOS_PER_SECOND).multiply(BigInteger.valueOf(1_000_000L)));
            long clampedAdd = accrued.min(BigInteger.valueOf(bucket.burstCapacityTokens() - replenished)).longValueExact();
            replenished += clampedAdd;
        }

        if (replenished < requestedTokens) {
            return new TokenConsumeResult(false, replenished, updatedTime);
        }
        return new TokenConsumeResult(true, replenished - requestedTokens, updatedTime);
    }

    /**
     * Dynamic programming solver over a layered stage cost matrix {@code stageCosts[stage][option]}
     * with transition penalty {@code switchPenalty} when changing option index between adjacent
     * stages. Returns the minimum total cost across all stages, or empty if no stages exist.
     */
    public static OptionalLong minLayeredExecutionCost(List<long[]> stageCosts, long switchPenalty) {
        Objects.requireNonNull(stageCosts, "stageCosts must not be null");
        if (switchPenalty < 0L) {
            throw new IllegalArgumentException("switchPenalty must be non-negative");
        }
        if (stageCosts.isEmpty()) {
            return OptionalLong.empty();
        }

        long[] firstStage = Objects.requireNonNull(stageCosts.get(0), "stage must not be null");
        if (firstStage.length == 0) {
            throw new IllegalArgumentException("Stage option array must not be empty");
        }

        long[] dp = Arrays.copyOf(firstStage, firstStage.length);
        for (int stage = 1; stage < stageCosts.size(); stage++) {
            long[] options = Objects.requireNonNull(stageCosts.get(stage), "stage must not be null");
            if (options.length == 0) {
                throw new IllegalArgumentException("Stage option array must not be empty");
            }
            long[] nextDp = new long[options.length];
            for (int curr = 0; curr < options.length; curr++) {
                long bestPrev = Long.MAX_VALUE;
                for (int prev = 0; prev < dp.length; prev++) {
                    if (dp[prev] == Long.MAX_VALUE) {
                        continue;
                    }
                    long penalty = (prev == curr) ? 0L : switchPenalty;
                    long candidate = safeAdd(dp[prev], penalty);
                    if (candidate < bestPrev) {
                        bestPrev = candidate;
                    }
                }
                nextDp[curr] = (bestPrev == Long.MAX_VALUE) ? Long.MAX_VALUE : safeAdd(bestPrev, options[curr]);
            }
            dp = nextDp;
        }

        long minTotal = Long.MAX_VALUE;
        for (long v : dp) {
            if (v < minTotal) {
                minTotal = v;
            }
        }
        return minTotal == Long.MAX_VALUE ? OptionalLong.empty() : OptionalLong.of(minTotal);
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