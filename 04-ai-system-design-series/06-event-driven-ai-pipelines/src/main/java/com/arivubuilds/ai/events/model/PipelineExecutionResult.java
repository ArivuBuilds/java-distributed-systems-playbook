package com.arivubuilds.ai.events.model;

import java.time.Instant;
import java.util.List;

public record PipelineExecutionResult(
        String eventId,
        String tenantId,
        String documentId,
        boolean duplicateSkipped,
        PipelineStage finalStage,
        int attemptsMade,
        List<String> emittedTopics,
        String dlqReason,
        Instant processedAt
) {
}
