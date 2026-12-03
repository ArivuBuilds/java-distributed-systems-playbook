package com.arivubuilds.ai.reflection.service;

import com.arivubuilds.ai.reflection.critic.DraftGeneratorAndCritic;
import com.arivubuilds.ai.reflection.model.ReflectionAgentRequest;
import com.arivubuilds.ai.reflection.model.ReflectionAgentResponse;
import com.arivubuilds.ai.reflection.model.ReflectionStepTrace;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs bounded self-reflection loops (Draft -> Critique -> Revise) until the critic score meets
 * the configured quality threshold or maxIterations is reached.
 */
@Service
public class ReflectionLoopOrchestrator {

    private final DraftGeneratorAndCritic generatorAndCritic;
    private final double qualityThreshold;
    private final int maxIterations;

    public ReflectionLoopOrchestrator(
            DraftGeneratorAndCritic generatorAndCritic,
            @Value("${ai.reflection.quality-threshold:0.85}") double qualityThreshold,
            @Value("${ai.reflection.max-iterations:3}") int maxIterations) {
        this.generatorAndCritic = generatorAndCritic;
        this.qualityThreshold = qualityThreshold;
        this.maxIterations = maxIterations;
    }

    public ReflectionAgentResponse runReflectionLoop(ReflectionAgentRequest request) {
        List<ReflectionStepTrace> traces = new ArrayList<>();
        String critiqueSummary = "";
        String currentDraft = "";
        double latestScore = 0.0;
        boolean converged = false;
        boolean maxReached = false;

        for (int iter = 1; iter <= maxIterations; iter++) {
            currentDraft = generatorAndCritic.generateDraft(
                    request.taskPrompt(),
                    request.groundingContext(),
                    iter,
                    critiqueSummary,
                    request.simulatePersistentLowQuality()
            );

            DraftGeneratorAndCritic.CriticEvaluation eval =
                    generatorAndCritic.critique(currentDraft, request.groundingContext(), qualityThreshold);
            latestScore = eval.score();

            traces.add(new ReflectionStepTrace(
                    iter,
                    currentDraft,
                    eval.score(),
                    eval.passed(),
                    eval.findings()
            ));

            if (eval.passed()) {
                converged = true;
                break;
            }

            critiqueSummary = String.join("; ", eval.findings());
            if (iter == maxIterations) {
                maxReached = true;
            }
        }

        String finalAnswer = converged
                ? currentDraft
                : "[Best-Effort After %d Reflection Cycles · Score=%.2f] %s".formatted(traces.size(), latestScore, currentDraft);

        return new ReflectionAgentResponse(
                request.sessionId(),
                request.tenantId(),
                traces.size(),
                converged,
                maxReached,
                latestScore,
                finalAnswer,
                List.copyOf(traces),
                Instant.now()
        );
    }
}
