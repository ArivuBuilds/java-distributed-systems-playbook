package com.arivubuilds.ai.tools.service;

import com.arivubuilds.ai.tools.model.AgentToolRequest;
import com.arivubuilds.ai.tools.model.AgentToolResponse;
import com.arivubuilds.ai.tools.model.ToolCallTrace;
import com.arivubuilds.ai.tools.registry.DomainToolHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Orchestrates deterministic LLM tool-use loops with per-request tool allow-lists,
 * strict argument validation, idempotency keys for mutating actions, and max-step circuit breaking.
 */
@Service
public class ToolExecutionOrchestrator {

    private static final Pattern POLICY_PATTERN = Pattern.compile("(POL-[0-9]{4,})");

    private final Map<String, DomainToolHandler> toolRegistry;
    private final Map<String, String> idempotencyCache = new ConcurrentHashMap<>();
    private final int maxLoopSteps;

    public ToolExecutionOrchestrator(
            List<DomainToolHandler> handlers,
            @Value("${ai.tools.max-loop-steps:4}") int maxLoopSteps) {
        this.toolRegistry = handlers.stream()
                .collect(Collectors.toUnmodifiableMap(DomainToolHandler::toolName, Function.identity()));
        this.maxLoopSteps = maxLoopSteps;
    }

    public AgentToolResponse runToolLoop(AgentToolRequest request) {
        String policyNumber = extractPolicyNumber(request.userGoal());
        List<PlannedToolCall> plan = planToolCalls(request.userGoal(), policyNumber);

        List<ToolCallTrace> traces = new ArrayList<>();
        int step = 0;
        boolean loopLimitReached = false;

        for (PlannedToolCall call : plan) {
            if (step >= maxLoopSteps) {
                loopLimitReached = true;
                break;
            }
            step++;

            if (!request.allowedTools().contains(call.toolName())) {
                traces.add(new ToolCallTrace(
                        step,
                        call.toolName(),
                        call.arguments(),
                        false,
                        false,
                        "BLOCKED: Tool '%s' is not in request allowedTools policy".formatted(call.toolName())
                ));
                continue;
            }

            DomainToolHandler handler = toolRegistry.get(call.toolName());
            if (handler == null) {
                traces.add(new ToolCallTrace(
                        step,
                        call.toolName(),
                        call.arguments(),
                        false,
                        false,
                        "ERROR: Unknown tool '%s'".formatted(call.toolName())
                ));
                continue;
            }

            String idempotencyKey = request.requestId() + ":" + call.toolName() + ":" + call.arguments().hashCode();
            if (handler.isMutating() && idempotencyCache.containsKey(idempotencyKey)) {
                traces.add(new ToolCallTrace(
                        step,
                        call.toolName(),
                        call.arguments(),
                        true,
                        true,
                        idempotencyCache.get(idempotencyKey)
                ));
                continue;
            }

            String observation = handler.execute(request.tenantId(), call.arguments());
            if (handler.isMutating()) {
                idempotencyCache.put(idempotencyKey, observation);
            }
            traces.add(new ToolCallTrace(
                    step,
                    call.toolName(),
                    call.arguments(),
                    true,
                    false,
                    observation
            ));
        }

        String summary = traces.stream()
                .map(t -> "[Step " + t.step() + " " + t.toolName() + "] " + t.observation())
                .collect(Collectors.joining(" | "));

        String finalAnswer = traces.isEmpty()
                ? "Direct LLM response (no external tools required) for: " + request.userGoal()
                : "Synthesized grounded answer from " + traces.size() + " tool step(s): " + summary;

        return new AgentToolResponse(
                request.requestId(),
                request.tenantId(),
                step,
                loopLimitReached,
                List.copyOf(traces),
                finalAnswer,
                Instant.now()
        );
    }

    public void clearIdempotencyCache() {
        idempotencyCache.clear();
    }

    private List<PlannedToolCall> planToolCalls(String goal, String policyNumber) {
        String lower = goal.toLowerCase();
        List<PlannedToolCall> calls = new ArrayList<>();
        if (lower.contains("status") || lower.contains("policy") || lower.contains("surrender") || lower.contains("beneficiary")) {
            calls.add(new PlannedToolCall("lookup_policy_status", Map.of("policyNumber", policyNumber)));
        }
        if (lower.contains("surrender") || lower.contains("cash value")) {
            calls.add(new PlannedToolCall("calculate_surrender_quote", Map.of("policyNumber", policyNumber)));
        }
        if (lower.contains("beneficiary")) {
            calls.add(new PlannedToolCall("update_beneficiary", Map.of(
                    "policyNumber", policyNumber,
                    "beneficiaryName", "Arivumani A"
            )));
        }
        if (lower.contains("infinite-loop")) {
            for (int i = 0; i < 6; i++) {
                calls.add(new PlannedToolCall("lookup_policy_status", Map.of("policyNumber", policyNumber, "iter", i)));
            }
        }
        return calls;
    }

    private String extractPolicyNumber(String goal) {
        Matcher matcher = POLICY_PATTERN.matcher(goal);
        return matcher.find() ? matcher.group(1) : "POL-1001";
    }

    private record PlannedToolCall(String toolName, Map<String, Object> arguments) {
    }
}
