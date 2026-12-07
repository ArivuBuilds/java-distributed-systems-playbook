package com.arivubuilds.internals.evolution.era2_java12_to_17;

import com.arivubuilds.internals.evolution.era2_java12_to_17.SealedPolicyDomainModel.AutoLiabilityCoverage;
import com.arivubuilds.internals.evolution.era2_java12_to_17.SealedPolicyDomainModel.TermLifeCoverage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Era2Java12To17Test {

    @Test
    void shouldComputeTeeingRangeAndFormatTextBlock() {
        var demo = new TeeingAndTextBlocksDemo();
        var range = demo.calculateQuoteRange(List.of(
                new BigDecimal("420.00"),
                new BigDecimal("1850.00"),
                new BigDecimal("790.00")
        ));

        assertEquals(new BigDecimal("420.00"), range.minPremium());
        assertEquals(new BigDecimal("1850.00"), range.maxPremium());

        String json = demo.formatQuoteJson("PREFERRED_PLUS", range);
        assertTrue(json.contains("\"riskTier\": \"TIER_1_LOW_RISK\""));
        assertTrue(json.contains("\"maxAnnualPremium\": 1850.00"));
    }

    @Test
    void shouldMatchSealedCoverageSubtypes() {
        var life = new TermLifeCoverage(new BigDecimal("1000000"), 20);
        var auto = new AutoLiabilityCoverage(new BigDecimal("250000"), new BigDecimal("500"));

        assertTrue(SealedPolicyDomainModel.describeCoverage(life).contains("Life Coverage: $1000000"));
        assertTrue(SealedPolicyDomainModel.describeCoverage(auto).contains("Auto P&C Coverage: Limit $250000"));
    }
}