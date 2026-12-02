package com.arivubuilds.ai.tools.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record AgentToolRequest(
        @NotBlank(message = "requestId is required for tool call idempotency")
        String requestId,
        @NotBlank(message = "tenantId is required")
        String tenantId,
        @NotBlank(message = "userGoal must not be blank")
        String userGoal,
        @NotEmpty(message = "allowedTools must contain at least one permitted tool")
        Set<String> allowedTools
) {
}
