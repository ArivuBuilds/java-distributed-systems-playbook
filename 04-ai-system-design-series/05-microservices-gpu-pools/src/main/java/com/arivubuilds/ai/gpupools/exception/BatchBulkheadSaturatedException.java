package com.arivubuilds.ai.gpupools.exception;

public class BatchBulkheadSaturatedException extends RuntimeException {

    private final String poolId;
    private final int currentQueueDepth;
    private final int maxQueueDepth;

    public BatchBulkheadSaturatedException(String poolId, int currentQueueDepth, int maxQueueDepth) {
        super("Batch bulkhead saturated on GPU pool '%s': queueDepth=%d, max=%d"
                .formatted(poolId, currentQueueDepth, maxQueueDepth));
        this.poolId = poolId;
        this.currentQueueDepth = currentQueueDepth;
        this.maxQueueDepth = maxQueueDepth;
    }

    public String getPoolId() {
        return poolId;
    }

    public int getCurrentQueueDepth() {
        return currentQueueDepth;
    }

    public int getMaxQueueDepth() {
        return maxQueueDepth;
    }
}
