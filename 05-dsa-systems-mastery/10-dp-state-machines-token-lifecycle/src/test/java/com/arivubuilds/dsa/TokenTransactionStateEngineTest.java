package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenTransactionStateEngineTest {

    @Test
    void enforcesTransactionLifecycleAndRejectsIllegalTransitions() {
        var auth = TokenTransactionStateEngine.transition(
                TokenTransactionStateEngine.TxState.PENDING,
                TokenTransactionStateEngine.TxEvent.AUTHORIZE
        );
        assertTrue(auth.accepted());
        assertEquals(TokenTransactionStateEngine.TxState.AUTHORIZED, auth.currentState());

        // Cannot settle directly from PENDING
        var illegalSettle = TokenTransactionStateEngine.transition(
                TokenTransactionStateEngine.TxState.PENDING,
                TokenTransactionStateEngine.TxEvent.SETTLE
        );
        assertFalse(illegalSettle.accepted());
        assertEquals(TokenTransactionStateEngine.TxState.PENDING, illegalSettle.currentState());

        var settled = TokenTransactionStateEngine.transition(
                auth.currentState(),
                TokenTransactionStateEngine.TxEvent.SETTLE
        );
        assertTrue(settled.accepted());
        assertEquals(TokenTransactionStateEngine.TxState.SETTLED, settled.currentState());

        // Terminal state rejects further transitions
        var afterTerminal = TokenTransactionStateEngine.transition(
                settled.currentState(),
                TokenTransactionStateEngine.TxEvent.CANCEL
        );
        assertFalse(afterTerminal.accepted());
    }

    @Test
    void replenishesTokensUpToBurstCapAndComputesDpPathCost() {
        var bucket = new TokenTransactionStateEngine.TokenBucketState(100L, 50.0, 20L, 0L);
        // 2 seconds later -> +100 tokens, capped at burstCapacity=100; consume 60 -> 40 left
        var consume = TokenTransactionStateEngine.replenishAndConsume(bucket, 2_000_000_000L, 60L);
        assertTrue(consume.permitted());
        assertEquals(40L, consume.remainingTokens());

        // Stage 0: [10, 50], Stage 1: [20, 5], Stage 2: [5, 40], switchPenalty = 3
        // Path 0->1->0: 10 + (5 + 3) + (5 + 3) = 26; Path 1->1->0: 50 + 5 + (5 + 3) = 63
        var minCost = TokenTransactionStateEngine.minLayeredExecutionCost(
                List.of(new long[]{10L, 50L}, new long[]{20L, 5L}, new long[]{5L, 40L}),
                3L
        );
        assertTrue(minCost.isPresent());
        assertEquals(26L, minCost.getAsLong());
    }
}