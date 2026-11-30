package com.arivubuilds.ai.gpupools.model;

import java.time.Instant;

public record GpuDispatchResponse(
        String requestId,
        String callerService,
        String tenantId,
        WorkloadType workloadType,
        TrafficClass trafficClass,
        String assignedPoolId,
        String gpuSku,
        int activeReplicas,
        double kvCacheUtilization,
        boolean autoscaleTriggered,
        String output,
        Instant timestamp
) {
}
