package com.arivubuilds.ai.serverless.service;

import com.arivubuilds.ai.serverless.model.ServerlessInferenceRequest;
import com.arivubuilds.ai.serverless.model.ServerlessInferenceResponse;
import com.arivubuilds.ai.serverless.pool.ServerlessWorkerPool;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Orchestrates serverless inference execution, warm-pool pre-warming, and cold-start
 * fallback to a lightweight compact model when latency SLA would otherwise be breached.
 */
@Service
public class ServerlessInferenceService {

    private final ServerlessWorkerPool workerPool;

    public ServerlessInferenceService(ServerlessWorkerPool workerPool) {
        this.workerPool = workerPool;
    }

    public ServerlessInferenceResponse infer(ServerlessInferenceRequest request) {
        ServerlessWorkerPool.LeaseResult lease = workerPool.leaseWorker();
        boolean fallbackUsed = lease.coldStart() && request.allowFallbackOnColdStart();
        long latency = fallbackUsed ? 45L : lease.simulatedLatencyMs();
        String output = fallbackUsed
                ? "[Fallback-Fast-Model:%s] Quick response during cold start for: %s"
                        .formatted(request.modelAlias(), request.prompt())
                : "[Serverless:%s/%s] Completed inference for: %s"
                        .formatted(lease.worker().getWorkerId(), request.modelAlias(), request.prompt());

        return new ServerlessInferenceResponse(
                UUID.randomUUID().toString(),
                request.tenantId(),
                request.modelAlias(),
                lease.worker().getWorkerId(),
                lease.coldStart(),
                fallbackUsed,
                latency,
                workerPool.countWarmWorkers(),
                output,
                Instant.now()
        );
    }

    public int prewarmPool(int targetWarmWorkers) {
        return workerPool.prewarm(Math.max(1, targetWarmWorkers));
    }
}
