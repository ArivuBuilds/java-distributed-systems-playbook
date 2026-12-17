package com.arivubuilds.dsa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Deterministic {@code O(V + E)} DAG topological ordering for service startup and reverse
 * rollback/compensation sequencing using Kahn's algorithm with cycle detection.
 */
public final class DagDependencyOrchestrator {

    private DagDependencyOrchestrator() {
    }

    public record DependencyEdge(String prerequisite, String dependent) {
        public DependencyEdge {
            Objects.requireNonNull(prerequisite, "prerequisite must not be null");
            Objects.requireNonNull(dependent, "dependent must not be null");
        }
    }

    public record ExecutionPlan(List<String> startupOrder, List<String> fullRollbackOrder) {
        public ExecutionPlan {
            startupOrder = List.copyOf(startupOrder);
            fullRollbackOrder = List.copyOf(fullRollbackOrder);
        }
    }

    public static final class CyclicDependencyException extends IllegalStateException {
        private final int orderedCount;
        private final int totalNodes;

        public CyclicDependencyException(String message, int orderedCount, int totalNodes) {
            super(message);
            this.orderedCount = orderedCount;
            this.totalNodes = totalNodes;
        }

        public int orderedCount() {
            return orderedCount;
        }

        public int totalNodes() {
            return totalNodes;
        }
    }

    /**
     * Computes a deterministic topological startup sequence and reverse rollback sequence across
     * {@code nodes} given directed edges {@code prerequisite -> dependent}.
     *
     * @throws CyclicDependencyException if the dependency graph contains one or more cycles
     */
    public static ExecutionPlan planExecution(Set<String> nodes, List<DependencyEdge> edges) {
        Objects.requireNonNull(nodes, "nodes must not be null");
        Objects.requireNonNull(edges, "edges must not be null");

        Map<String, List<String>> adjacency = new LinkedHashMap<>();
        Map<String, Integer> inDegree = new HashMap<>();

        for (String node : nodes) {
            Objects.requireNonNull(node, "node must not be null");
            adjacency.put(node, new ArrayList<>());
            inDegree.put(node, 0);
        }

        Set<String> seenEdges = new HashSet<>();
        for (DependencyEdge edge : edges) {
            if (!inDegree.containsKey(edge.prerequisite()) || !inDegree.containsKey(edge.dependent())) {
                throw new IllegalArgumentException("Edge references undeclared node: " + edge);
            }
            String edgeKey = edge.prerequisite() + "->" + edge.dependent();
            if (seenEdges.add(edgeKey)) {
                adjacency.get(edge.prerequisite()).add(edge.dependent());
                inDegree.compute(edge.dependent(), (k, v) -> v + 1);
            }
        }

        PriorityQueue<String> readyQueue = new PriorityQueue<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                readyQueue.offer(entry.getKey());
            }
        }

        List<String> ordered = new ArrayList<>(nodes.size());
        while (!readyQueue.isEmpty()) {
            String current = readyQueue.poll();
            ordered.add(current);

            for (String neighbor : adjacency.get(current)) {
                int updatedDegree = inDegree.get(neighbor) - 1;
                inDegree.put(neighbor, updatedDegree);
                if (updatedDegree == 0) {
                    readyQueue.offer(neighbor);
                }
            }
        }

        if (ordered.size() != nodes.size()) {
            throw new CyclicDependencyException(
                    "Dependency cycle detected: ordered " + ordered.size() + " of " + nodes.size() + " nodes",
                    ordered.size(),
                    nodes.size()
            );
        }

        List<String> rollback = new ArrayList<>(ordered);
        Collections.reverse(rollback);
        return new ExecutionPlan(ordered, rollback);
    }

    /**
     * Derives the rollback/compensation sequence for a subset of steps that were actually executed
     * (in execution order), reversing them so later steps compensate before earlier prerequisites.
     */
    public static List<String> rollbackExecutedSteps(List<String> executedStepsInOrder) {
        Objects.requireNonNull(executedStepsInOrder, "executedStepsInOrder must not be null");
        List<String> reversed = new ArrayList<>(executedStepsInOrder);
        Collections.reverse(reversed);
        return List.copyOf(reversed);
    }
}