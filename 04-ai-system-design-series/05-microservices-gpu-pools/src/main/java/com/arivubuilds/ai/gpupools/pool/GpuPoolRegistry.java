package com.arivubuilds.ai.gpupools.pool;

import com.arivubuilds.ai.gpupools.model.WorkloadType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registry of specialized GPU pools partitioned by model memory footprint and latency SLA.
 */
@Component
public class GpuPoolRegistry {

    private final Map<WorkloadType, GpuPoolState> pools = new EnumMap<>(WorkloadType.class);

    public GpuPoolRegistry() {
        pools.put(WorkloadType.EMBEDDING_RERANK,
                new GpuPoolState("pool-a-embed-rerank", "NVIDIA-L4-24GB", WorkloadType.EMBEDDING_RERANK, 2, 0.30));
        pools.put(WorkloadType.FAST_INTERACTIVE_CHAT,
                new GpuPoolState("pool-b-fast-8b-chat", "NVIDIA-L40S-48GB", WorkloadType.FAST_INTERACTIVE_CHAT, 2, 0.45));
        pools.put(WorkloadType.HEAVY_REASONING,
                new GpuPoolState("pool-c-70b-reasoning", "NVIDIA-H100-80GB-TP2", WorkloadType.HEAVY_REASONING, 1, 0.50));
    }

    public GpuPoolState getPool(WorkloadType workloadType) {
        return pools.get(workloadType);
    }

    public void resetAllPools() {
        pools.get(WorkloadType.EMBEDDING_RERANK).resetForTest(2, 0.30);
        pools.get(WorkloadType.FAST_INTERACTIVE_CHAT).resetForTest(2, 0.45);
        pools.get(WorkloadType.HEAVY_REASONING).resetForTest(1, 0.50);
    }
}
