package com.arivubuilds.ai.gpupools.service;

import com.arivubuilds.ai.gpupools.exception.BatchBulkheadSaturatedException;
import com.arivubuilds.ai.gpupools.model.GpuDispatchRequest;
import com.arivubuilds.ai.gpupools.model.GpuDispatchResponse;
import com.arivubuilds.ai.gpupools.model.TrafficClass;
import com.arivubuilds.ai.gpupools.pool.GpuPoolRegistry;
import com.arivubuilds.ai.gpupools.pool.GpuPoolState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Routes CPU microservice requests to specialized GPU pools with bulkhead protection for BATCH_P2
 * traffic and KV-cache / token-pressure autoscaling evaluation.
 */
@Service
public class GpuPoolSchedulerService {

    private final GpuPoolRegistry poolRegistry;
    private final double kvCacheScaleUpThreshold;
    private final int batchMaxQueueDepth;

    public GpuPoolSchedulerService(
            GpuPoolRegistry poolRegistry,
            @Value("${gpu-pools.kv-cache-scale-up-threshold:0.80}") double kvCacheScaleUpThreshold,
            @Value("${gpu-pools.batch-max-queue-depth:4}") int batchMaxQueueDepth) {
        this.poolRegistry = poolRegistry;
        this.kvCacheScaleUpThreshold = kvCacheScaleUpThreshold;
        this.batchMaxQueueDepth = batchMaxQueueDepth;
    }

    public GpuDispatchResponse dispatch(GpuDispatchRequest request) {
        GpuPoolState pool = poolRegistry.getPool(request.workloadType());
        boolean batchSlotAcquired = false;

        if (request.trafficClass() == TrafficClass.BATCH_P2) {
            int depth = pool.incrementQueuedBatchJobs();
            batchSlotAcquired = true;
            if (depth > batchMaxQueueDepth) {
                pool.decrementQueuedBatchJobs();
                throw new BatchBulkheadSaturatedException(pool.getPoolId(), depth, batchMaxQueueDepth);
            }
        }

        try {
            boolean scaled = pool.evaluateAndAutoscaleOnKvCache(kvCacheScaleUpThreshold, request.estimatedTokens());
            String output = "[%s/%s] Executed %s (%s) for %s"
                    .formatted(pool.getPoolId(), pool.getGpuSku(), request.workloadType(),
                            request.trafficClass(), request.payload());

            return new GpuDispatchResponse(
                    UUID.randomUUID().toString(),
                    request.callerService(),
                    request.tenantId(),
                    request.workloadType(),
                    request.trafficClass(),
                    pool.getPoolId(),
                    pool.getGpuSku(),
                    pool.getReplicas(),
                    round4(pool.getKvCacheUtilization()),
                    scaled,
                    output,
                    Instant.now()
            );
        } finally {
            if (batchSlotAcquired) {
                pool.decrementQueuedBatchJobs();
            }
        }
    }

    private double round4(double val) {
        return Math.round(val * 10_000.0) / 10_000.0;
    }
}
