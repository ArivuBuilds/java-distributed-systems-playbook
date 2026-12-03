package com.arivubuilds.ai.reflection.critic;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates iterative answer drafts and evaluates factual grounding, policy citation completeness,
 * and absence of unverified claims.
 */
@Component
public class DraftGeneratorAndCritic {

    public String generateDraft(String taskPrompt, String groundingContext, int iteration,
                                String previousCritique, boolean simulatePersistentLowQuality) {
        if (simulatePersistentLowQuality) {
            return "Draft #" + iteration + ": Unverified general claim without statutory policy citation.";
        }
        if (iteration == 1) {
            return "Draft #1: Policy allows cancellation during the free-look window for " + taskPrompt;
        }
        return "Draft #" + iteration + " [Grounded]: Per [" + groundingContext
                + "], statutory free-look cancellation grants full premium refund within 30 days with policy citation.";
    }

    public CriticEvaluation critique(String draft, String groundingContext, double threshold) {
        List<String> findings = new ArrayList<>();
        double score = 0.40;

        boolean hasWindow = draft.contains("30 days")
                || (draft.contains("statutory") && !draft.contains("without statutory"));
        if (hasWindow) {
            score += 0.25;
        } else {
            findings.add("Missing statutory window details");
        }

        boolean hasCitation = draft.contains("[" + groundingContext + "]")
                || (draft.contains("policy citation") && !draft.contains("without statutory policy citation"));
        if (hasCitation) {
            score += 0.25;
        } else {
            findings.add("Missing explicit grounding citation against context: " + groundingContext);
        }

        boolean noUnverifiedClaim = !draft.toLowerCase().contains("unverified");
        if (noUnverifiedClaim) {
            score += 0.05;
        } else {
            findings.add("Contains unverified claim language");
        }

        double rounded = Math.round(Math.min(1.0, score) * 100.0) / 100.0;
        return new CriticEvaluation(rounded, rounded >= threshold, List.copyOf(findings));
    }

    public record CriticEvaluation(double score, boolean passed, List<String> findings) {
    }
}
