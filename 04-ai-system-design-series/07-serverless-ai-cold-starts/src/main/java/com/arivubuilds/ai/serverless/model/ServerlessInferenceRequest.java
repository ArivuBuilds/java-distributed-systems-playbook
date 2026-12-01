package com.arivubuilds.ai.serverless.model;

import jakarta.validation.constraints.NotBlank;

public record ServerlessInferenceRequest(
        @NotBlank(message = "tenantId is required")
        String tenantId,
        @NotBlank(message = "modelAlias is required")
        String modelAlias,
        @NotBlank(message = "prompt must not be blank")
        String prompt,
        boolean allowFallbackOnColdStart
) {
}
