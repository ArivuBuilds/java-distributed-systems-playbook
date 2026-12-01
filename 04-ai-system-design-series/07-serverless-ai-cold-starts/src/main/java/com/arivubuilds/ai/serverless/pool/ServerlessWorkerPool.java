package com.arivubuilds.ai.serverless.pool;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages scale-to-zero / serverless inference workers with idle-timeout eviction,
 * minimum warm-pool pre-warming, and cold-start latency tracking.
 */
@Component
public class ServerlessWorkerPool {

    public static final class WorkerSlot {
        private final String workerId;
        private boolean warm;
        private Instant lastActiveAt;

        public WorkerSlot(String workerId, boolean warm, Instant lastActiveAt) {
            this.workerId = workerId;
            this.warm = warm;
            this.lastActiveAt = lastActiveAt;
        }

        public String getWorkerId() {
            return workerId;
        }

        public boolean isWarm() {
            return warm;
        }

        public void markWarm(Instant now) {
            this.warm = true;
            this.lastActiveAt = now;
        }

        public void markCold() {
            this.warm = false;
        }

        public Instant getLastActiveAt() {
            return lastActiveAt;
        }
    }

    private final CopyOnWriteArrayList<WorkerSlot> workers = new CopyOnWriteArrayList<>();
    private final AtomicInteger seq = new AtomicInteger(0);
    private final long coldStartPenaltyMs;
    private final long warmIdleTimeoutSeconds;
    private final int minWarmWorkers;
    private volatile Clock clock = Clock.systemUTC();

    public ServerlessWorkerPool(
            @Value("${ai.serverless.cold-start-penalty-ms:2800}") long coldStartPenaltyMs,
            @Value("${ai.serverless.warm-idle-timeout-seconds:300}") long warmIdleTimeoutSeconds,
            @Value("${ai.serverless.min-warm-workers:1}") int minWarmWorkers) {
        this.coldStartPenaltyMs = coldStartPenaltyMs;
        this.warmIdleTimeoutSeconds = warmIdleTimeoutSeconds;
        this.minWarmWorkers = minWarmWorkers;
    }

    public void setClock(Clock clock) {
        this.clock = clock;
    }

    public long getColdStartPenaltyMs() {
        return coldStartPenaltyMs;
    }

    public void evictIdleWorkers() {
        Instant now = Instant.now(clock);
        int warmCount = countWarmWorkers();
        for (WorkerSlot slot : workers) {
            if (slot.isWarm() && warmCount > minWarmWorkers) {
                long idleSeconds = now.getEpochSecond() - slot.getLastActiveAt().getEpochSecond();
                if (idleSeconds >= warmIdleTimeoutSeconds) {
                    slot.markCold();
                    warmCount--;
                }
            }
        }
    }

    public int prewarm(int targetWarmCount) {
        Instant now = Instant.now(clock);
        int warmedNow = 0;
        while (countWarmWorkers() < targetWarmCount) {
            WorkerSlot slot = acquireOrCreateColdSlot();
            slot.markWarm(now);
            warmedNow++;
        }
        return warmedNow;
    }

    public LeaseResult leaseWorker() {
        evictIdleWorkers();
        Instant now = Instant.now(clock);
        for (WorkerSlot slot : workers) {
            if (slot.isWarm()) {
                slot.markWarm(now);
                return new LeaseResult(slot, false, 18L);
            }
        }
        WorkerSlot coldSlot = acquireOrCreateColdSlot();
        coldSlot.markWarm(now);
        return new LeaseResult(coldSlot, true, coldStartPenaltyMs + 25L);
    }

    public int countWarmWorkers() {
        int count = 0;
        for (WorkerSlot slot : workers) {
            if (slot.isWarm()) {
                count++;
            }
        }
        return count;
    }

    public List<WorkerSlot> snapshotWorkers() {
        return new ArrayList<>(workers);
    }

    public void scaleToZero() {
        workers.clear();
        seq.set(0);
    }

    private WorkerSlot acquireOrCreateColdSlot() {
        for (WorkerSlot slot : workers) {
            if (!slot.isWarm()) {
                return slot;
            }
        }
        WorkerSlot created = new WorkerSlot("sls-worker-" + seq.incrementAndGet(), false, Instant.now(clock));
        workers.add(created);
        return created;
    }

    public record LeaseResult(WorkerSlot worker, boolean coldStart, long simulatedLatencyMs) {
    }
}
