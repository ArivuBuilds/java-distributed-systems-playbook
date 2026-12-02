package com.arivubuilds.ai.tools.model;

import java.util.Map;

public record ToolCallTrace(
        int step,
        String toolName,
        Map<String, Object> arguments,
        boolean authorized,
        boolean cachedIdempotentHit,
        String observation
) {
}
