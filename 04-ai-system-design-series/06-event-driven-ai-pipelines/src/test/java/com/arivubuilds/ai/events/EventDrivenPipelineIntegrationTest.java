package com.arivubuilds.ai.events;

import com.arivubuilds.ai.events.model.DocumentIngestEvent;
import com.arivubuilds.ai.events.model.PipelineExecutionResult;
import com.arivubuilds.ai.events.model.PipelineStage;
import com.arivubuilds.ai.events.store.IdempotencyAndDlqStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EventDrivenPipelineIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IdempotencyAndDlqStore store;

    @BeforeEach
    void setUp() {
        store.reset();
    }

    @Test
    void shouldProcessEventThroughStagesAndDeduplicateAtLeastOnceRedelivery() throws Exception {
        DocumentIngestEvent event = new DocumentIngestEvent(
                "evt-policy-1001",
                "tenant-zinnia",
                "doc-rider-99",
                "Whole life policy endorsement text",
                false
        );

        PipelineExecutionResult first = postIngest(event);
        assertThat(first.duplicateSkipped()).isFalse();
        assertThat(first.finalStage()).isEqualTo(PipelineStage.ENRICHED_AND_INDEXED);
        assertThat(first.attemptsMade()).isEqualTo(1);
        assertThat(first.emittedTopics()).containsExactly(
                "ai.doc.chunked-embedded",
                "ai.doc.vector-indexed",
                "ai.doc.enrichment-completed"
        );

        // Redeliver same eventId (simulating Kafka at-least-once replay)
        PipelineExecutionResult duplicate = postIngest(event);
        assertThat(duplicate.duplicateSkipped()).isTrue();
        assertThat(duplicate.attemptsMade()).isEqualTo(0);
        assertThat(duplicate.emittedTopics()).isEmpty();
    }

    @Test
    void shouldRetryBoundedTimesAndRoutePoisonEventsToDeadLetterQueue() throws Exception {
        DocumentIngestEvent badEvent = new DocumentIngestEvent(
                "evt-poison-777",
                "tenant-zinnia",
                "doc-corrupt-12",
                "Malformed binary payload",
                true
        );

        PipelineExecutionResult result = postIngest(badEvent);
        assertThat(result.finalStage()).isEqualTo(PipelineStage.DEAD_LETTERED);
        assertThat(result.attemptsMade()).isEqualTo(3); // 1 initial + 2 retries
        assertThat(result.emittedTopics()).containsExactly("ai.doc.dlq");
        assertThat(result.dlqReason()).contains("Corrupt PDF/embedding schema");

        MvcResult dlqRes = mockMvc.perform(get("/api/v1/ai-events/dlq"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(dlqRes.getResponse().getContentAsString()).contains("evt-poison-777");
    }

    private PipelineExecutionResult postIngest(DocumentIngestEvent event) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/ai-events/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(event)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(
                result.getResponse().getContentAsString(), PipelineExecutionResult.class);
    }
}
