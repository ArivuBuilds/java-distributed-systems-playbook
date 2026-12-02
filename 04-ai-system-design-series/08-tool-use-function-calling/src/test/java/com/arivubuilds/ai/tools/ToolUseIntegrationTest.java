package com.arivubuilds.ai.tools;

import com.arivubuilds.ai.tools.model.AgentToolRequest;
import com.arivubuilds.ai.tools.model.AgentToolResponse;
import com.arivubuilds.ai.tools.registry.BeneficiaryUpdateTool;
import com.arivubuilds.ai.tools.service.ToolExecutionOrchestrator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ToolUseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ToolExecutionOrchestrator orchestrator;

    @Autowired
    private BeneficiaryUpdateTool beneficiaryUpdateTool;

    @BeforeEach
    void setUp() {
        orchestrator.clearIdempotencyCache();
        beneficiaryUpdateTool.resetCount();
    }

    @Test
    void shouldChainAuthorizedReadToolsAndSynthesizeGroundedAnswer() throws Exception {
        AgentToolRequest req = new AgentToolRequest(
                "req-tool-01",
                "tenant-zinnia",
                "Check status and calculate surrender quote for policy POL-8821",
                Set.of("lookup_policy_status", "calculate_surrender_quote")
        );

        AgentToolResponse res = postExecute(req);
        assertThat(res.stepsExecuted()).isEqualTo(2);
        assertThat(res.loopLimitReached()).isFalse();
        assertThat(res.toolTraces()).allMatch(t -> t.authorized());
        assertThat(res.finalAnswer()).contains("POL-8821").contains("$42,150.00");
    }

    @Test
    void shouldBlockUnauthorizedMutatingToolWhenNotInAllowList() throws Exception {
        AgentToolRequest req = new AgentToolRequest(
                "req-tool-02",
                "tenant-zinnia",
                "Check policy POL-8821 and update beneficiary",
                Set.of("lookup_policy_status") // update_beneficiary NOT permitted
        );

        AgentToolResponse res = postExecute(req);
        assertThat(res.stepsExecuted()).isEqualTo(2);
        assertThat(res.toolTraces().get(0).authorized()).isTrue();
        assertThat(res.toolTraces().get(1).authorized()).isFalse();
        assertThat(res.toolTraces().get(1).observation()).contains("BLOCKED");
        assertThat(beneficiaryUpdateTool.getMutationCount()).isEqualTo(0);
    }

    @Test
    void shouldEnforceIdempotencyOnReplayedMutatingToolCalls() throws Exception {
        AgentToolRequest req = new AgentToolRequest(
                "req-idem-99",
                "tenant-zinnia",
                "Update beneficiary on policy POL-8821",
                Set.of("lookup_policy_status", "update_beneficiary")
        );

        AgentToolResponse first = postExecute(req);
        assertThat(beneficiaryUpdateTool.getMutationCount()).isEqualTo(1);
        assertThat(first.toolTraces().get(1).cachedIdempotentHit()).isFalse();

        // Replay identical requestId: mutating tool must NOT execute twice
        AgentToolResponse replay = postExecute(req);
        assertThat(beneficiaryUpdateTool.getMutationCount()).isEqualTo(1);
        assertThat(replay.toolTraces().get(1).cachedIdempotentHit()).isTrue();
    }

    @Test
    void shouldHaltRunawayToolLoopsAtConfiguredMaxSteps() throws Exception {
        AgentToolRequest req = new AgentToolRequest(
                "req-loop-01",
                "tenant-zinnia",
                "Trigger infinite-loop test on POL-8821",
                Set.of("lookup_policy_status")
        );

        AgentToolResponse res = postExecute(req);
        assertThat(res.stepsExecuted()).isEqualTo(4);
        assertThat(res.loopLimitReached()).isTrue();
    }

    private AgentToolResponse postExecute(AgentToolRequest request) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/ai-tools/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(
                result.getResponse().getContentAsString(), AgentToolResponse.class);
    }
}
