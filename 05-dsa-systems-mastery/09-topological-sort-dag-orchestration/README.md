# Day 09: Graphs & Topological Sort (DAG Orchestration)

## Architectural Overview

Multi-step workflow orchestrators, build pipelines, and microservice dependency graphs must execute tasks in valid dependency order while rejecting cyclic configurations:

- **Ad-Hoc Sequential / Recursive Execution Anti-Pattern:** Hardcoding step order or running unguarded recursion fails to parallelize independent stages and hangs on circular dependencies.
- **Kahn's Topological Sort Orchestrator (`DagDependencyOrchestrator`):** Tracks node in-degrees (`O(V + E)`) to group dependency-free tasks into parallel execution waves and detect cycles deterministically.

```mermaid
flowchart LR
    Graph["Task Dependency Graph<br/>(Nodes + Directed Edges)"]
    Kahn["Kahn's In-Degree Queue<br/>(Wave-by-Wave Resolution)"]
    Plan["Parallel Execution Waves"]
    CycleErr["Cycle Detected Exception<br/>(Visited < V)"]

    Graph --> Kahn
    Kahn -->|"Visited == V"| Plan
    Kahn -.->|"Unresolved In-Degrees"| CycleErr

    style Kahn fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style CycleErr fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Kahn's Topological Sort (`O(V + E)`) | Ad-Hoc / Unvalidated Ordering |
| :--- | :--- | :--- |
| **Cycle Detection** | Explicit (`ordered.size() < nodeCount`) | Often discovered only at runtime/deadlock |
| **Ordering Guarantee** | Respects every DAG prerequisite edge | Prone to drift as dependencies evolve |
| **Rollback Derivation** | Supports reversing completed execution order | Hard to maintain safely across multi-step flows |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/09-topological-sort-dag-orchestration/pom.xml -Dnet.bytebuddy.experimental=true
```