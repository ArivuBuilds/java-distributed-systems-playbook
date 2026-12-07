package com.arivubuilds.internals.evolution.era4_java22_to_27;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Java 25 LTS:
 * 1. ScopedValue (JEP 506) — Immutable, leak-free context propagation across Virtual Threads.
 * 2. Flexible Constructor Bodies (JEP 513) — Invariant validation before super().
 */
public class ScopedValueAndConstructorDemo {

    public static final ScopedValue<String> TENANT_ID = ScopedValue.newInstance();
    public static final ScopedValue<String> CORRELATION_ID = ScopedValue.newInstance();

    public static abstract class AbstractContract {
        private final String contractId;

        protected AbstractContract(String contractId) {
            this.contractId = contractId;
        }

        public String contractId() {
            return contractId;
        }
    }

    public static final class LifePolicyContract extends AbstractContract {
        private final BigDecimal faceAmount;

        public LifePolicyContract(String contractId, BigDecimal faceAmount) {
            Objects.requireNonNull(contractId, "contractId must not be null");
            if (faceAmount == null || faceAmount.signum() <= 0) {
                throw new IllegalArgumentException("Face amount must be positive");
            }
            super(contractId);
            this.faceAmount = faceAmount;
        }

        public BigDecimal faceAmount() {
            return faceAmount;
        }
    }
}