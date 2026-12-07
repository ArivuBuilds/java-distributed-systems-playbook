package com.arivubuilds.internals.evolution.era1_java8_to_11;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class PolicyStreamAndOptionalDemo {

    public record PolicySummary(String policyNumber, String productLine, BigDecimal annualPremium, LocalDate issueDate) {}

    public Map<String, BigDecimal> aggregatePremiumByProduct(List<PolicySummary> policies) {
        return policies.stream()
                .collect(Collectors.groupingBy(
                        PolicySummary::productLine,
                        Collectors.reducing(BigDecimal.ZERO, PolicySummary::annualPremium, BigDecimal::add)
                ));
    }

    public Optional<Integer> calculateOldestPolicyTenureYears(List<PolicySummary> policies, LocalDate asOfDate) {
        return policies.stream()
                .min(Comparator.comparing(PolicySummary::issueDate))
                .map(p -> Period.between(p.issueDate(), asOfDate).getYears());
    }

    public String verifyPolicyAsync(String policyNumber) {
        return CompletableFuture.supplyAsync(() -> policyNumber)
                .thenApply(id -> "Audit verified for " + id)
                .join();
    }
}