package com.arivubuilds.internals.evolution.era1_java8_to_11;

import com.arivubuilds.internals.evolution.era1_java8_to_11.PolicyStreamAndOptionalDemo.PolicySummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Era1Java8To11Test {

    @Test
    void shouldAggregatePremiumsAndCalculateOldestTenure() {
        var demo = new PolicyStreamAndOptionalDemo();
        var policies = List.of(
                new PolicySummary("POL-101", "TERM_LIFE", new BigDecimal("1200.00"), LocalDate.of(2021, 5, 10)),
                new PolicySummary("POL-102", "WHOLE_LIFE", new BigDecimal("4800.00"), LocalDate.of(2019, 11, 1)),
                new PolicySummary("POL-103", "TERM_LIFE", new BigDecimal("950.00"), LocalDate.of(2024, 2, 15))
        );

        var aggregated = demo.aggregatePremiumByProduct(policies);
        assertEquals(new BigDecimal("2150.00"), aggregated.get("TERM_LIFE"));
        assertEquals(new BigDecimal("4800.00"), aggregated.get("WHOLE_LIFE"));

        var tenure = demo.calculateOldestPolicyTenureYears(policies, LocalDate.of(2026, 12, 7));
        assertEquals(7, tenure.orElseThrow());
        assertEquals("Audit verified for POL-102", demo.verifyPolicyAsync("POL-102"));
    }

    @Test
    void shouldCreateUnmodifiableCollectionsAndHttp2Client() {
        var demo = new ModernHttpAndCollectionsDemo();
        var carriers = demo.getSupportedCarriers();

        assertThrows(UnsupportedOperationException.class, () -> carriers.add("NEW_CARRIER"));
        assertEquals("POLICY_BOUND | POL-8821", demo.normalizePayload("  POLICY_BOUND | POL-8821  \n"));
        assertEquals(HttpClient.Version.HTTP_2, demo.createHttp2Client().version());
        assertEquals("API-GATEWAY", demo.buildHttp2RateRequest("https://api.example.internal/v1/rates")
                .headers().firstValue("X-Channel").orElseThrow());
    }
}