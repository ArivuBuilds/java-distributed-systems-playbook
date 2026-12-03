package com.arivubuilds.ai.reflection.model;

import java.time.Instant;
import java.util.List;

public record ReflectionAgentResponse(
        String sessionId,
        String tenantId,
        int iterationsExecuted,
        boolean converged,
        boolean maxIterationsReached,
        double finalScore,
        String finalAnswer,
        List<ReflectionStepTrace> traces,
        Instant timestamp
) {
}
