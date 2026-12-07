package com.arivubuilds.internals.evolution.era3_java18_to_21;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;

/**
 * Java 21 LTS: Virtual Threads (JEP 444), ReentrantLock vs synchronized pinning,
 * and Semaphore backpressure to protect downstream HikariCP database pools.
 */
public class VirtualThreadsAndLocksDemo {

    private final Semaphore dbPoolBulkhead;
    private final ReentrantLock cacheRefreshLock = new ReentrantLock();
    private final AtomicInteger maxConcurrentDbCalls = new AtomicInteger(0);
    private final AtomicInteger activeDbCalls = new AtomicInteger(0);

    public VirtualThreadsAndLocksDemo(int maxDbConnections) {
        this.dbPoolBulkhead = new Semaphore(maxDbConnections);
    }

    public int executeBoundedUnderwritingBatch(int concurrentRequests) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, concurrentRequests).forEach(reqId ->
                    executor.submit(() -> handleUnderwritingRequest(reqId))
            );
        }
        return maxConcurrentDbCalls.get();
    }

    private void handleUnderwritingRequest(int requestId) {
        try {
            // 1. Simulated external REST call (unmounts virtual thread from OS carrier)
            Thread.sleep(Duration.ofMillis(10));

            // 2. Pinning-safe ReentrantLock guard
            cacheRefreshLock.lock();
            try {
                if (requestId == 0) {
                    Thread.sleep(Duration.ofMillis(2));
                }
            } finally {
                cacheRefreshLock.unlock();
            }

            // 3. Semaphore bulkhead bounds downstream JDBC concurrency
            dbPoolBulkhead.acquire();
            try {
                int current = activeDbCalls.incrementAndGet();
                maxConcurrentDbCalls.accumulateAndGet(current, Math::max);
                Thread.sleep(Duration.ofMillis(5));
                activeDbCalls.decrementAndGet();
            } finally {
                dbPoolBulkhead.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}