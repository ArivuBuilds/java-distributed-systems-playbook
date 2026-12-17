package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DagDependencyOrchestratorTest {

    @Test
    void ordersDiamondDagAndDerivesReverseRollback() {
        Set<String> services = Set.of("config-db", "auth-api", "ledger-api", "gateway");
        List<DagDependencyOrchestrator.DependencyEdge> edges = List.of(
                new DagDependencyOrchestrator.DependencyEdge("config-db", "auth-api"),
                new DagDependencyOrchestrator.DependencyEdge("config-db", "ledger-api"),
                new DagDependencyOrchestrator.DependencyEdge("auth-api", "gateway"),
                new DagDependencyOrchestrator.DependencyEdge("ledger-api", "gateway")
        );

        var plan = DagDependencyOrchestrator.planExecution(services, edges);

        assertEquals(List.of("config-db", "auth-api", "ledger-api", "gateway"), plan.startupOrder());
        assertEquals(List.of("gateway", "ledger-api", "auth-api", "config-db"), plan.fullRollbackOrder());

        List<String> partialRollback = DagDependencyOrchestrator.rollbackExecutedSteps(
                List.of("config-db", "auth-api", "ledger-api")
        );
        assertEquals(List.of("ledger-api", "auth-api", "config-db"), partialRollback);
    }

    @Test
    void failsFastOnDependencyCycle() {
        Set<String> services = Set.of("svc-a", "svc-b", "svc-c");
        List<DagDependencyOrchestrator.DependencyEdge> cyclicEdges = List.of(
                new DagDependencyOrchestrator.DependencyEdge("svc-a", "svc-b"),
                new DagDependencyOrchestrator.DependencyEdge("svc-b", "svc-c"),
                new DagDependencyOrchestrator.DependencyEdge("svc-c", "svc-a")
        );

        var ex = assertThrows(
                DagDependencyOrchestrator.CyclicDependencyException.class,
                () -> DagDependencyOrchestrator.planExecution(services, cyclicEdges)
        );
        assertEquals(0, ex.orderedCount());
        assertEquals(3, ex.totalNodes());
    }
}