package com.arivubuilds.ai.reflection.model;

import java.util.List;

public record ReflectionStepTrace(
        int iteration,
        String draftOutput,
        double criticScore,
        boolean passedThreshold,
        List<String> critiqueFindings
) {
}
