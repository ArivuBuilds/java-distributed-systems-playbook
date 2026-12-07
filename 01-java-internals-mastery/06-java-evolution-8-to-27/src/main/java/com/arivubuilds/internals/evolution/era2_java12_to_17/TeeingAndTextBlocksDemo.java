package com.arivubuilds.internals.evolution.era2_java12_to_17;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class TeeingAndTextBlocksDemo {

    public record QuoteRange(BigDecimal minPremium, BigDecimal maxPremium) {}

    public QuoteRange calculateQuoteRange(List<BigDecimal> premiums) {
        return premiums.stream().collect(Collectors.teeing(
                Collectors.minBy(BigDecimal::compareTo),
                Collectors.maxBy(BigDecimal::compareTo),
                (min, max) -> new QuoteRange(min.orElse(BigDecimal.ZERO), max.orElse(BigDecimal.ZERO))
        ));
    }

    public String resolveRiskTier(String underwritingClass) {
        return switch (underwritingClass) {
            case "PREFERRED_PLUS", "PREFERRED" -> "TIER_1_LOW_RISK";
            case "STANDARD" -> "TIER_2_STANDARD";
            default -> {
                yield "TIER_3_MANUAL_UNDERWRITING";
            }
        };
    }

    public String formatQuoteJson(String underwritingClass, QuoteRange range) {
        return """
                {
                  "riskTier": "%s",
                  "minAnnualPremium": %s,
                  "maxAnnualPremium": %s
                }
                """.formatted(resolveRiskTier(underwritingClass), range.minPremium(), range.maxPremium());
    }
}