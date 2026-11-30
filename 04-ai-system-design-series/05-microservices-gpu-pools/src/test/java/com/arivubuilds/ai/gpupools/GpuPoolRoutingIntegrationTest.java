package com.arivubuilds.ai.gpupools;

import com.arivubuilds.ai.gpupools.model.GpuDispatchRequest;
import com.arivubuilds.ai.gpupools.model.GpuDispatchResponse;
import com.arivubuilds.ai.gpupools.model.TrafficClass;
import com.arivubuilds.ai.gpupools.model.WorkloadType;
import com.arivubuilds.ai.gpupools.pool.GpuPoolRegistry;
import com.arivubuilds.ai.gpupools.pool.GpuPoolState;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GpuPoolRoutingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GpuPoolRegistry poolRegistry;

    @BeforeEach
    void setUp() {
        poolRegistry.resetAllPools();
    }

    @Test
    void shouldRouteWorkloadsToSpecializedGpuPoolsBySku() throws Exception {
        GpuDispatchResponse embedRes = postDispatch(new GpuDispatchRequest(
                "rag-ingestion-service", "tenant-zinnia",
                WorkloadType.EMBEDDING_RERANK, TrafficClass.BATCH_P2,
                "Embed policy endorsement chunks", 512));
        assertThat(embedRes.assignedPoolId()).isEqualTo("pool-a-embed-rerank");
        assertThat(embedRes.gpuSku()).isEqualTo("NVIDIA-L4-24GB");

        GpuDispatchResponse chatRes = postDispatch(new GpuDispatchRequest(
                "agent-copilot-service", "tenant-zinnia",
                WorkloadType.FAST_INTERACTIVE_CHAT, TrafficClass.INTERACTIVE_P0,
                "Answer advisor coverage lookup", 256));
        assertThat(chatRes.assignedPoolId()).isEqualTo("pool-b-fast-8b-chat");
        assertThat(chatRes.gpuSku()).isEqualTo("NVIDIA-L40S-48GB");

        GpuDispatchResponse reasoningRes = postDispatch(new GpuDispatchRequest(
                "claims-adjudication-service", "tenant-zinnia",
                WorkloadType.HEAVY_REASONING, TrafficClass.INTERACTIVE_P0,
                "Adjudicate complex contestability claim", 2048));
        assertThat(reasoningRes.assignedPoolId()).isEqualTo("pool-c-70b-reasoning");
        assertThat(reasoningRes.gpuSku()).isEqualTo("NVIDIA-H100-80GB-TP2");
    }

    @Test
    void shouldTriggerReplicaScaleUpWhenKvCacheSaturationCrossesThreshold() throws Exception {
        GpuPoolState reasoningPool = poolRegistry.getPool(WorkloadType.HEAVY_REASONING);
        assertThat(reasoningPool.getReplicas()).isEqualTo(1);

        GpuDispatchResponse response = postDispatch(new GpuDispatchRequest(
                "underwriting-service", "tenant-zinnia",
                WorkloadType.HEAVY_REASONING, TrafficClass.INTERACTIVE_P0,
                "Large context underwriting risk assessment", 2400));

        assertThat(response.autoscaleTriggered()).isTrue();
        assertThat(response.activeReplicas()).isEqualTo(2);
    }

    @Test
    void shouldShedExcessBatchP2RequestsWhenBulkheadQueueExceedsMaxDepth() throws Exception {
        GpuPoolState embedPool = poolRegistry.getPool(WorkloadType.EMBEDDING_RERANK);
        // Pre-occupy 4 batch slots to simulate saturation
        for (int i = 0; i < 4; i++) {
            embedPool.incrementQueuedBatchJobs();
        }

        // Next BATCH_P2 request pushes queue depth to 5 (> max 4) and must be shed with HTTP 429
        mockMvc.perform(post("/api/v1/gpu-pools/dispatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GpuDispatchRequest(
                                "bulk-doc-indexer", "tenant-zinnia",
                                WorkloadType.EMBEDDING_RERANK, TrafficClass.BATCH_P2,
                                "Index 10,000 archival PDFs", 1024))))
                .andExpect(status().isTooManyRequests());

        // Interactive P0 traffic on the same pool remains accepted
        MvcResult p0Result = mockMvc.perform(post("/api/v1/gpu-pools/dispatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GpuDispatchRequest(
                                "realtime-search-service", "tenant-zinnia",
                                WorkloadType.EMBEDDING_RERANK, TrafficClass.INTERACTIVE_P0,
                                "Rerank top 20 live search hits", 128))))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(p0Result.getResponse().getContentAsString()).contains("pool-a-embed-rerank");

        // Verify concurrent burst drains cleanly
        embedPool.resetForTest(2, 0.30);
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                tasks.add(() -> mockMvc.perform(post("/api/v1/gpu-pools/dispatch")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new GpuDispatchRequest(
                                        "bulk-doc-indexer", "tenant-zinnia",
                                        WorkloadType.EMBEDDING_RERANK, TrafficClass.BATCH_P2,
                                        "Concurrent batch job", 128))))
                        .andReturn().getResponse().getStatus());
            }
            List<Future<Integer>> futures = pool.invokeAll(tasks);
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> f : futures) {
                statuses.add(f.get());
            }
            assertThat(statuses).contains(200);
        }
    }

    private GpuDispatchResponse postDispatch(GpuDispatchRequest request) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/gpu-pools/dispatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(
                result.getResponse().getContentAsString(), GpuDispatchResponse.class);
    }
}
