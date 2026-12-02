package com.arivubuilds.ai.tools.registry;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PolicyLookupTool implements DomainToolHandler {

    @Override
    public String toolName() {
        return "lookup_policy_status";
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
        return "Policy[%s] for tenant[%s]: ACTIVE, FaceAmount=$500,000, FreeLookEligible=TRUE"
                .formatted(policyNumber, tenantId);
    }
}
