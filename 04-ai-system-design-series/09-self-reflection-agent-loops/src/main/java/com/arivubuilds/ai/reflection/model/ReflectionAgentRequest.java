package com.arivubuilds.ai.reflection.model;

import jakarta.validation.constraints.NotBlank;

public record ReflectionAgentRequest(
        @NotBlank(message = "sessionId is required")
        String sessionId,
        @NotBlank(message = "tenantId is required")
        String tenantId,
        @NotBlank(message = "taskPrompt is required")
        String taskPrompt,
        @NotBlank(message = "groundingContext is required for self-verification")
        String groundingContext,
        boolean simulatePersistentLowQuality
) {
}
