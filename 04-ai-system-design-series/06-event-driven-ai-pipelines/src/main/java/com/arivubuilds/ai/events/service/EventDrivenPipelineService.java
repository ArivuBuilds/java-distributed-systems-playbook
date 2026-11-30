package com.arivubuilds.ai.events.service;

import com.arivubuilds.ai.events.model.DocumentIngestEvent;
import com.arivubuilds.ai.events.model.PipelineExecutionResult;
import com.arivubuilds.ai.events.model.PipelineStage;
import com.arivubuilds.ai.events.store.IdempotencyAndDlqStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes asynchronous AI enrichment stages (chunk/embed -> index/notify) with idempotent
 * event deduplication, bounded retries, and Dead-Letter Queue routing.
 */
@Service
public class EventDrivenPipelineService {

    private final IdempotencyAndDlqStore store;
    private final int maxRetries;

    public EventDrivenPipelineService(
            IdempotencyAndDlqStore store,
            @Value("${ai.pipeline.max-retries:2}") int maxRetries) {
        this.store = store;
        this.maxRetries = maxRetries;
    }

    public PipelineExecutionResult processEvent(DocumentIngestEvent event) {
        if (!store.markIfFirstSeen(event.eventId())) {
            return new PipelineExecutionResult(
                    event.eventId(),
                    event.tenantId(),
                    event.documentId(),
                    true,
                    PipelineStage.ENRICHED_AND_INDEXED,
                    0,
                    List.of(),
                    null,
                    Instant.now()
            );
        }

        int attempts = 0;
        while (true) {
            attempts++;
            try {
                if (event.simulatePermanentFailure()) {
                    throw new IllegalStateException("Corrupt PDF/embedding schema for document " + event.documentId());
                }

                List<String> topics = new ArrayList<>();
                // Stage 1: Chunk & Embed
                topics.add("ai.doc.chunked-embedded");
                // Stage 2: Fan-out to Vector Index & Downstream Audit/Notification
                topics.add("ai.doc.vector-indexed");
                topics.add("ai.doc.enrichment-completed");

                return new PipelineExecutionResult(
                        event.eventId(),
                        event.tenantId(),
                        event.documentId(),
                        false,
                        PipelineStage.ENRICHED_AND_INDEXED,
                        attempts,
                        List.copyOf(topics),
                        null,
                        Instant.now()
                );
            } catch (RuntimeException ex) {
                if (attempts > maxRetries) {
                    PipelineExecutionResult dlqResult = new PipelineExecutionResult(
                            event.eventId(),
                            event.tenantId(),
                            event.documentId(),
                            false,
                            PipelineStage.DEAD_LETTERED,
                            attempts,
                            List.of("ai.doc.dlq"),
                            ex.getMessage(),
                            Instant.now()
                    );
                    store.recordDeadLetter(dlqResult);
                    return dlqResult;
                }
            }
        }
    }
}
