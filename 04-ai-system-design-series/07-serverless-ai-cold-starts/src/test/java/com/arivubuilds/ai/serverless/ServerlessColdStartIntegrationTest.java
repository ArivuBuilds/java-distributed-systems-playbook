package com.arivubuilds.ai.serverless;

import com.arivubuilds.ai.serverless.model.ServerlessInferenceRequest;
import com.arivubuilds.ai.serverless.model.ServerlessInferenceResponse;
import com.arivubuilds.ai.serverless.pool.ServerlessWorkerPool;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ServerlessColdStartIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ServerlessWorkerPool workerPool;

    @BeforeEach
    void setUp() {
        workerPool.setClock(Clock.systemUTC());
        workerPool.scaleToZero();
    }

    @Test
    void shouldExperienceColdStartOnFirstRequestAndServeWarmOnSubsequentRequest() throws Exception {
        ServerlessInferenceRequest req = new ServerlessInferenceRequest(
                "tenant-zinnia", "policy-summarizer-7b", "Summarize term policy riders.", false);

        ServerlessInferenceResponse first = postInfer(req);
        assertThat(first.coldStartOccurred()).isTrue();
        assertThat(first.effectiveLatencyMs()).isGreaterThan(1000L);

        ServerlessInferenceResponse second = postInfer(req);
        assertThat(second.coldStartOccurred()).isFalse();
        assertThat(second.effectiveLatencyMs()).isLessThan(100L);
        assertThat(second.workerId()).isEqualTo(first.workerId());
    }

    @Test
    void shouldAvoidColdStartWhenPrewarmedBeforeTrafficSpike() throws Exception {
        mockMvc.perform(post("/api/v1/serverless-ai/prewarm")
                        .param("targetWarmWorkers", "2"))
                .andExpect(status().isOk());

        ServerlessInferenceResponse res = postInfer(new ServerlessInferenceRequest(
                "tenant-zinnia", "policy-summarizer-7b", "Check grace period rules.", false));

        assertThat(res.coldStartOccurred()).isFalse();
        assertThat(res.warmWorkersAvailable()).isEqualTo(2);
    }

    @Test
    void shouldDegradeToFallbackModelOnColdStartWhenFallbackEnabled() throws Exception {
        ServerlessInferenceResponse res = postInfer(new ServerlessInferenceRequest(
                "tenant-zinnia", "heavy-claims-70b", "Review contestability clause.", true));

        assertThat(res.coldStartOccurred()).isTrue();
        assertThat(res.fallbackUsed()).isTrue();
        assertThat(res.effectiveLatencyMs()).isLessThan(200L);
        assertThat(res.output()).contains("[Fallback-Fast-Model:");
    }

    @Test
    void shouldEvictIdleWorkerPastTimeoutWhileRetainingMinWarmPool() throws Exception {
        Instant t0 = Instant.parse("2026-11-24T12:00:00Z");
        workerPool.setClock(Clock.fixed(t0, ZoneOffset.UTC));
        workerPool.prewarm(2);
        assertThat(workerPool.countWarmWorkers()).isEqualTo(2);

        // Advance past 300s idle timeout: one worker becomes cold, minWarmWorkers=1 stays warm
        workerPool.setClock(Clock.fixed(t0.plusSeconds(310), ZoneOffset.UTC));
        workerPool.evictIdleWorkers();
        assertThat(workerPool.countWarmWorkers()).isEqualTo(1);
    }

    private ServerlessInferenceResponse postInfer(ServerlessInferenceRequest request) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/serverless-ai/infer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(
                result.getResponse().getContentAsString(), ServerlessInferenceResponse.class);
    }
}
