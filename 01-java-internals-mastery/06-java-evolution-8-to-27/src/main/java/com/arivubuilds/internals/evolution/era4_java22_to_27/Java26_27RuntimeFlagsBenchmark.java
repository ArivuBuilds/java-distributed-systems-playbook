package com.arivubuilds.internals.evolution.era4_java22_to_27;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * Java 25–27 Runtime Inspection:
 * Measures retained heap delta under 64-bit Compact Object Headers (default in Java 27 via JEP 534).
 */
public class Java26_27RuntimeFlagsBenchmark {

    public record QuoteSnapshot(long quoteId, int termYears, double premium) {}

    public long measureRetainedHeapBytes(int objectCount) {
        Runtime runtime = Runtime.getRuntime();
        System.gc();
        long beforeBytes = runtime.totalMemory() - runtime.freeMemory();

        List<QuoteSnapshot> quotes = new ArrayList<>(objectCount);
        for (int i = 0; i < objectCount; i++) {
            quotes.add(new QuoteSnapshot(i, 20, 425.50 + i));
        }

        System.gc();
        long afterBytes = runtime.totalMemory() - runtime.freeMemory();
        return Math.max(0L, afterBytes - beforeBytes + (quotes.isEmpty() ? 0 : 0));
    }

    public List<String> activeJvmFlags() {
        return ManagementFactory.getRuntimeMXBean().getInputArguments();
    }
}