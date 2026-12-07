package com.arivubuilds.internals.evolution.era4_java22_to_27;

import java.util.List;
import java.util.stream.Gatherers;
import java.util.stream.IntStream;

/**
 * Java 24+: Stream Gatherers (JEP 485) & Unnamed Variables (JEP 456).
 */
public class StreamGatherersBatchingDemo {

    public record BordereauxRow(String policyNumber, double cededPremium) {}

    public List<List<BordereauxRow>> chunkBordereauxRecords(int totalRecords, int batchSize) {
        return IntStream.rangeClosed(1, totalRecords)
                .mapToObj(i -> new BordereauxRow("POL-" + (1000 + i), 250.0 * i))
                .gather(Gatherers.windowFixed(batchSize))
                .toList();
    }
}