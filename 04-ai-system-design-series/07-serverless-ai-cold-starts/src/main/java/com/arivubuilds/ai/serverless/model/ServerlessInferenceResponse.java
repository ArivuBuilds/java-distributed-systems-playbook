package com.arivubuilds.ai.serverless.model;

import java.time.Instant;

public record ServerlessInferenceResponse(
        String requestId,
        String tenantId,
        String modelAlias,
        String workerId,
        boolean coldStartOccurred,
        boolean fallbackUsed,
        long effectiveLatencyMs,
        int warmWorkersAvailable,
        String output,
        Instant timestamp
) {
}
