package com.arivubuilds.ai.reflection;

import com.arivubuilds.ai.reflection.model.ReflectionAgentRequest;
import com.arivubuilds.ai.reflection.model.ReflectionAgentResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SelfReflectionAgentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCritiqueInitialDraftAndConvergeOnSecondReflectionIteration() throws Exception {
        ReflectionAgentRequest req = new ReflectionAgentRequest(
                "sess-refl-01",
                "tenant-zinnia",
                "Explain free-look cancellation refund eligibility",
                "POLICY-SEC-14.2",
                false
        );

        MvcResult result = mockMvc.perform(post("/api/v1/ai-reflection/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        ReflectionAgentResponse res = objectMapper.readValue(
                result.getResponse().getContentAsString(), ReflectionAgentResponse.class);

        assertThat(res.iterationsExecuted()).isEqualTo(2);
        assertThat(res.converged()).isTrue();
        assertThat(res.maxIterationsReached()).isFalse();
        assertThat(res.finalScore()).isGreaterThanOrEqualTo(0.85);
        assertThat(res.traces().get(0).passedThreshold()).isFalse();
        assertThat(res.traces().get(1).passedThreshold()).isTrue();
        assertThat(res.finalAnswer()).contains("POLICY-SEC-14.2");
    }

    @Test
    void shouldStopAtMaxIterationsWhenCriticScoreNeverReachesThreshold() throws Exception {
        ReflectionAgentRequest req = new ReflectionAgentRequest(
                "sess-refl-cap",
                "tenant-zinnia",
                "Explain free-look cancellation refund eligibility",
                "POLICY-SEC-14.2",
                true
        );

        MvcResult result = mockMvc.perform(post("/api/v1/ai-reflection/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        ReflectionAgentResponse res = objectMapper.readValue(
                result.getResponse().getContentAsString(), ReflectionAgentResponse.class);

        assertThat(res.iterationsExecuted()).isEqualTo(3);
        assertThat(res.converged()).isFalse();
        assertThat(res.maxIterationsReached()).isTrue();
        assertThat(res.finalAnswer()).startsWith("[Best-Effort After 3 Reflection Cycles");
    }
}
