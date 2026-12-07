package com.arivubuilds.internals.evolution.era2_java12_to_17;

import java.math.BigDecimal;

/**
 * Java 16 to Java 17 LTS:
 * Immutable Records, Pattern Matching for instanceof, and Sealed Interfaces for closed domain hierarchies.
 */
public class SealedPolicyDomainModel {

    public sealed interface InsuranceCoverage permits TermLifeCoverage, AutoLiabilityCoverage {}

    public record TermLifeCoverage(BigDecimal deathBenefit, int termYears) implements InsuranceCoverage {}

    public record AutoLiabilityCoverage(BigDecimal bodilyInjuryLimit, BigDecimal deductible) implements InsuranceCoverage {}

    public static String describeCoverage(InsuranceCoverage coverage) {
        // Java 16: Pattern matching for instanceof (eliminates explicit cast boilerplate)
        if (coverage instanceof TermLifeCoverage life) {
            return "Life Coverage: $" + life.deathBenefit() + " for " + life.termYears() + " years";
        } else if (coverage instanceof AutoLiabilityCoverage auto) {
            return "Auto P&C Coverage: Limit $" + auto.bodilyInjuryLimit() + " (Deductible $" + auto.deductible() + ")";
        }
        throw new IllegalStateException("Unexpected coverage type: " + coverage);
    }

    public static void main(String[] args) {
        System.out.println(describeCoverage(new TermLifeCoverage(new BigDecimal("1000000"), 20)));
        System.out.println(describeCoverage(new AutoLiabilityCoverage(new BigDecimal("250000"), new BigDecimal("500"))));
    }
}