package com.arivubuilds.internals.evolution.era3_java18_to_21;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Java 21 LTS: Sealed Interfaces + Record Patterns + Guarded Pattern Matching for switch.
 */
public class PatternMatchingStateMachine {

    public sealed interface PolicyEvent permits QuoteCreated, PolicyIssued, EndorsementApplied, ClaimFiled {}

    public record QuoteCreated(String quoteId, BigDecimal annualPremium, boolean straightThroughEligible)
            implements PolicyEvent {}

    public record PolicyIssued(String policyNumber, String carrierCode, Instant issuedAt)
            implements PolicyEvent {}

    public record EndorsementApplied(String policyNumber, String changeType, BigDecimal premiumDelta)
            implements PolicyEvent {}

    public record ClaimFiled(String claimId, String policyNumber, BigDecimal reserveAmount)
            implements PolicyEvent {}

    private static final BigDecimal HIGH_VALUE_THRESHOLD = new BigDecimal("50000.00");

    public static String route(PolicyEvent event) {
        return switch (event) {
            case QuoteCreated(var id, var premium, var stp)
                    when stp && premium.compareTo(HIGH_VALUE_THRESHOLD) <= 0 ->
                    "[STP-BIND] Auto-issuing quote " + id + " ($" + premium + ")";

            case QuoteCreated(var id, var premium, _) ->
                    "[UW-QUEUE] Routing quote " + id + " ($" + premium + ") to Senior Underwriter";

            case PolicyIssued(var policyNo, var carrier, var issuedAt) ->
                    "[KAFKA-OUTBOX] Policy " + policyNo + " bound on carrier " + carrier + " at " + issuedAt;

            case EndorsementApplied(var policyNo, var type, var delta) when delta.signum() > 0 ->
                    "[BILLING-DEBIT] Policy " + policyNo + " (" + type + ") additional premium: +$" + delta;

            case EndorsementApplied(var policyNo, var type, var delta) ->
                    "[BILLING-CREDIT] Policy " + policyNo + " (" + type + ") refund/no-charge: $" + delta;

            case ClaimFiled(var claimId, var policyNo, var reserve) ->
                    "[FNOL-RESERVE] Claim " + claimId + " on policy " + policyNo + " | Initial IBNR: $" + reserve;
        };
    }
}