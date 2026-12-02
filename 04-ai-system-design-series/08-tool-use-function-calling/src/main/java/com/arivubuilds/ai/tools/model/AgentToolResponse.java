package com.arivubuilds.ai.tools.model;

import java.time.Instant;
import java.util.List;

public record AgentToolResponse(
        String requestId,
        String tenantId,
        int stepsExecuted,
        boolean loopLimitReached,
        List<ToolCallTrace> toolTraces,
        String finalAnswer,
        Instant timestamp
) {
}
