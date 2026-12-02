package com.arivubuilds.ai.tools.registry;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SurrenderQuoteTool implements DomainToolHandler {

    @Override
    public String toolName() {
        return "calculate_surrender_quote";
    }

    @Override
    public boolean isMutating() {
        return false;
    }

    @Override
    public String execute(String tenantId, Map<String, Object> arguments) {
        Object policyNumber = arguments.get("policyNumber");
        if (policyNumber == null || policyNumber.toString().isBlank()) {
            throw new IllegalArgumentException("Schema validation failed: 'policyNumber' is required");
        }
        return "SurrenderQuote[%s]: CashSurrenderValue=$42,150.00, SurrenderCharge=$0.00"
                .formatted(policyNumber);
    }
}
