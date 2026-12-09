# Day 04: Fast & Slow Pointers (State Cycle Detection)

## Architectural Overview

Workflow engines, redirect chains, and linked state transitions can enter infinite loops due to misconfigured routing rules or cyclic references:

- **Visited-Set Tracking Anti-Pattern:** Allocating a `HashSet` of visited states on every traversal creates per-request heap pressure and `O(N)` memory growth on deep transition chains.
- **Floyd's Tortoise & Hare Cycle Detector (`StateTransitionCycleDetector`):** Advances slow (`1x`) and fast (`2x`) pointers to detect cycles and locate exact loop entry states in `O(N)` time and `O(1)` auxiliary space.

```mermaid
flowchart LR
    Start["Initial State Node"]
    Traverse["Slow Pointer (1 step)<br/>Fast Pointer (2 steps)"]
    Decision{"Pointers Meet or<br/>Terminal Reached?"}
    Terminal["Acyclic Termination<br/>(Valid Path)"]
    Cycle["Cycle Detected & Entry Located<br/>(O(1) Space Guard)"]

    Start --> Traverse --> Decision
    Decision -->|"Fast Hits Null"| Terminal
    Decision -.->|"Slow == Fast"| Cycle

    style Traverse fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Cycle fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Fast & Slow Pointers (`O(1)` Space) | Visited Set Traversal (`O(N)` Space) |
| :--- | :--- | :--- |
| **Auxiliary Memory** | `O(1)` index variables | `O(N)` tracked states per traversal |
| **Graph Scope** | Deterministic single-successor chains/tables | General multi-branch directed graphs |
| **Termination Safety** | Guaranteed via terminal `-1` + `maxSteps` guard | Requires explicit bounds on large graphs |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/04-fast-slow-pointer-cycle-detection/pom.xml -Dnet.bytebuddy.experimental=true
```