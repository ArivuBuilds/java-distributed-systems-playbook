package com.arivubuilds.internals.evolution.era3_java18_to_21;

import com.arivubuilds.internals.evolution.era3_java18_to_21.PatternMatchingStateMachine.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.SequencedCollection;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class Era3Java18To21Test {

    @Test
    void shouldExhaustivelyRoutePolicyEventsWithRecordPatterns() {
        var stpQuote = new QuoteCreated("Q-1001", new BigDecimal("1200.00"), true);
        var highValueQuote = new QuoteCreated("Q-1002", new BigDecimal("85000.00"), true);
        var claim = new ClaimFiled("CLM-7741", "POL-99812", new BigDecimal("25000.00"));

        assertTrue(PatternMatchingStateMachine.route(stpQuote).startsWith("[STP-BIND]"));
        assertTrue(PatternMatchingStateMachine.route(highValueQuote).startsWith("[UW-QUEUE]"));
        assertTrue(PatternMatchingStateMachine.route(claim).startsWith("[FNOL-RESERVE]"));
    }

    @Test
    void shouldSupportSequencedCollectionOperations() {
        SequencedCollection<String> stages = new ArrayList<>(List.of("DRAFT", "QUOTED", "BOUND", "ACTIVE"));
        assertEquals("DRAFT", stages.getFirst());
        assertEquals("ACTIVE", stages.getLast());
        assertEquals(List.of("ACTIVE", "BOUND", "QUOTED", "DRAFT"), stages.reversed());
    }

    @Test
    void shouldEnforceSemaphoreBackpressureAcrossVirtualThreads() {
        var bulkhead = new Semaphore(10);
        var maxObservedConcurrency = new AtomicInteger(0);
        var currentActive = new AtomicInteger(0);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 200).forEach(i -> executor.submit(() -> {
                try {
                    bulkhead.acquire();
                    int active = currentActive.incrementAndGet();
                    maxObservedConcurrency.accumulateAndGet(active, Math::max);
                    Thread.sleep(Duration.ofMillis(5));
                    currentActive.decrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    bulkhead.release();
                }
            }));
        }

        assertTrue(maxObservedConcurrency.get() <= 10, "Semaphore bulkhead must cap DB concurrency at 10");
    }
}