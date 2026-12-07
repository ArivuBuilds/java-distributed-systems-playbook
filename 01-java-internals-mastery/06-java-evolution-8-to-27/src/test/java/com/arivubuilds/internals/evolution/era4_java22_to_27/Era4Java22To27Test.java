package com.arivubuilds.internals.evolution.era4_java22_to_27;

import com.arivubuilds.internals.evolution.era4_java22_to_27.ScopedValueAndConstructorDemo.LifePolicyContract;
import com.arivubuilds.internals.evolution.era4_java22_to_27.StreamGatherersBatchingDemo.BordereauxRow;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.stream.Gatherers;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class Era4Java22To27Test {

    @Test
    void shouldBatchRecordsUsingStreamGatherersWindowFixed() {
        var batches = IntStream.rangeClosed(1, 12)
                .mapToObj(i -> new BordereauxRow("POL-" + i, 100.0))
                .gather(Gatherers.windowFixed(5))
                .toList();

        assertEquals(3, batches.size());
        assertEquals(5, batches.get(0).size());
        assertEquals(2, batches.get(2).size());
    }

    @Test
    void shouldPropagateScopedValueAndAutoUnbindAfterScope() {
        ScopedValue.where(ScopedValueAndConstructorDemo.TENANT_ID, "ZINNIA-US")
                .run(() -> assertEquals("ZINNIA-US", ScopedValueAndConstructorDemo.TENANT_ID.get()));

        assertThrows(NoSuchElementException.class, ScopedValueAndConstructorDemo.TENANT_ID::get);
    }

    @Test
    void shouldValidateArgumentsBeforeSuperInFlexibleConstructor() {
        assertThrows(IllegalArgumentException.class,
                () -> new LifePolicyContract("TPP-100", BigDecimal.ZERO));

        var valid = new LifePolicyContract("TPP-100", new BigDecimal("250000"));
        assertEquals("TPP-100", valid.contractId());
    }
}