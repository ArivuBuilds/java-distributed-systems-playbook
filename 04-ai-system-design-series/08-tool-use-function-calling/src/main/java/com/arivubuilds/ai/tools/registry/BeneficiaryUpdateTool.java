package com.arivubuilds.ai.tools.registry;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class BeneficiaryUpdateTool implements DomainToolHandler {

    private final AtomicInteger mutationCount = new AtomicInteger(0);

    @Override
    public String toolName() {
        return "update_beneficiary";
    }

    @Override
    public boolean isMutating() {
        return true;
    }

    @Override
    public String execute(String tenantId, Map<String, Object> arguments) {
        Object policyNumber = arguments.get("policyNumber");
        Object beneficiaryName = arguments.get("beneficiaryName");
        if (policyNumber == null || beneficiaryName == null) {
            throw new IllegalArgumentException("Schema validation failed: 'policyNumber' and 'beneficiaryName' required");
        }
        int seq = mutationCount.incrementAndGet();
        return "BeneficiaryUpdated[tx=%d, policy=%s, primaryBeneficiary=%s]"
                .formatted(seq, policyNumber, beneficiaryName);
    }

    public int getMutationCount() {
        return mutationCount.get();
    }

    public void resetCount() {
        mutationCount.set(0);
    }
}
