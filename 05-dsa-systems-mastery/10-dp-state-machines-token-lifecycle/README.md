# Day 10: DP & State Machines (Token & Transaction Lifecycle)

## Architectural Overview

Payment processors, quota replenishing engines, and multi-stage routing planners require strict state invariants, overflow-safe arithmetic, and minimum-cost path selection:

- **Scattered Boolean Flag & Greedy Routing Anti-Pattern:** Checking `isAuthorized && !isCancelled` across services allows illegal state transitions under duplicate events, while greedy per-stage routing misses globally optimal paths.
- **Guarded FSM + DP Cost Engine (`TokenTransactionStateEngine`):** Enforces an explicit transition matrix, performs `BigInteger`-guarded nanosecond token replenishment, and solves multi-stage execution costs via dynamic programming.

```mermaid
flowchart LR
    Event["Incoming TxEvent /<br/>Stage Cost Matrix"]
    Guard["Transition Table &<br/>Overflow-Safe Token Check"]
    DP["Layered DP Cost Solver<br/>(Min Total + Switch Penalty)"]
    Result["Deterministic State /<br/>Optimal Execution Cost"]

    Event --> Guard --> DP --> Result

    style Guard fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style DP fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Explicit State Machine + DP | Ad-Hoc Flags / Direct Mutation |
| :--- | :--- | :--- |
| **Transition Safety** | Only valid `(state, event)` edges succeed | Easy for invalid/out-of-order jumps to occur |
| **Quota & Cost Control** | Bounded burst caps & memoized/DP path costs | Prone to drift, overflow, or repeated scans |
| **Testability** | Deterministic transition & DP invariants | Requires brittle integration/branch coverage |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/10-dp-state-machines-token-lifecycle/pom.xml -Dnet.bytebuddy.experimental=true
```