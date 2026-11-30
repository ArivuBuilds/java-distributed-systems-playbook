package com.arivubuilds.ai.gpupools.pool;

import com.arivubuilds.ai.gpupools.model.WorkloadType;

import java.util.concurrent.atomic.AtomicInteger;

public class GpuPoolState {

    private final String poolId;
    private final String gpuSku;
    private final WorkloadType supportedWorkload;
    private final AtomicInteger replicas;
    private final AtomicInteger queuedBatchJobs = new AtomicInteger(0);
    private volatile double kvCacheUtilization;

    public GpuPoolState(String poolId, String gpuSku, WorkloadType supportedWorkload,
                        int initialReplicas, double initialKvCacheUtilization) {
        this.poolId = poolId;
        this.gpuSku = gpuSku;
        this.supportedWorkload = supportedWorkload;
        this.replicas = new AtomicInteger(initialReplicas);
        this.kvCacheUtilization = initialKvCacheUtilization;
    }

    public String getPoolId() {
        return poolId;
    }

    public String getGpuSku() {
        return gpuSku;
    }

    public WorkloadType getSupportedWorkload() {
        return supportedWorkload;
    }

    public int getReplicas() {
        return replicas.get();
    }

    public int getQueuedBatchJobs() {
        return queuedBatchJobs.get();
    }

    public int incrementQueuedBatchJobs() {
        return queuedBatchJobs.incrementAndGet();
    }

    public void decrementQueuedBatchJobs() {
        queuedBatchJobs.updateAndGet(v -> Math.max(0, v - 1));
    }

    public double getKvCacheUtilization() {
        return kvCacheUtilization;
    }

    public void setKvCacheUtilization(double kvCacheUtilization) {
        this.kvCacheUtilization = kvCacheUtilization;
    }

    public boolean evaluateAndAutoscaleOnKvCache(double threshold, int additionalTokens) {
        double projected = Math.min(1.0, kvCacheUtilization + (additionalTokens / 4000.0));
        this.kvCacheUtilization = projected;
        if (projected >= threshold) {
            replicas.incrementAndGet();
            this.kvCacheUtilization = Math.max(0.35, projected * 0.60);
            return true;
        }
        return false;
    }

    public void resetForTest(int initialReplicas, double initialKvUtilization) {
        replicas.set(initialReplicas);
        queuedBatchJobs.set(0);
        this.kvCacheUtilization = initialKvUtilization;
    }
}
