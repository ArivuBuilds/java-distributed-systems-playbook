package com.arivubuilds.internals.evolution.era3_java18_to_21;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedCollection;
import java.util.SequencedMap;

/**
 * Java 21 LTS: SequencedCollection & SequencedMap (JEP 431).
 */
public class SequencedAuditTrailDemo {

    public SequencedCollection<String> createAuditTrail(List<String> stages) {
        return new ArrayList<>(stages);
    }

    public SequencedMap<String, String> createStageTimeline() {
        SequencedMap<String, String> timeline = new LinkedHashMap<>();
        timeline.put("QUOTED", "2026-12-07T09:00:00Z");
        timeline.put("BOUND", "2026-12-07T09:05:12Z");
        timeline.put("ACTIVE", "2026-12-07T09:05:45Z");
        return timeline;
    }
}