package com.arivubuilds.ai.gpupools.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record GpuDispatchRequest(
        @NotBlank(message = "callerService is required")
        String callerService,
        @NotBlank(message = "tenantId is required")
        String tenantId,
        @NotNull(message = "workloadType is required")
        WorkloadType workloadType,
        @NotNull(message = "trafficClass is required")
        TrafficClass trafficClass,
        @NotBlank(message = "payload must not be blank")
        String payload,
        @Min(value = 1, message = "estimatedTokens must be >= 1")
        int estimatedTokens
) {
}
