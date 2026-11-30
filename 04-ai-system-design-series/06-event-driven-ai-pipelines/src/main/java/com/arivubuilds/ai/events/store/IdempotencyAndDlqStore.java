package com.arivubuilds.ai.events.store;

import com.arivubuilds.ai.events.model.PipelineExecutionResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tracks processed eventIds for at-least-once consumer idempotency and captures poison/failed
 * events in a Dead-Letter Queue (DLQ) without blocking partition progress.
 */
@Component
public class IdempotencyAndDlqStore {

    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();
    private final List<PipelineExecutionResult> deadLetterQueue = new CopyOnWriteArrayList<>();

    public boolean markIfFirstSeen(String eventId) {
        return processedEventIds.add(eventId);
    }

    public void recordDeadLetter(PipelineExecutionResult dlqEntry) {
        deadLetterQueue.add(dlqEntry);
    }

    public List<PipelineExecutionResult> getDeadLetterQueue() {
        return List.copyOf(deadLetterQueue);
    }

    public void reset() {
        processedEventIds.clear();
        deadLetterQueue.clear();
    }
}
