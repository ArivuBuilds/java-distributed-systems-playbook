# Day 09: Self-Reflection and Agent Loops

## Architectural Overview

Iterative critique-and-revise loops can improve answer or plan quality, but without state-machine rules and strict stop conditions they can spin endlessly or burn excessive tokens:

- **Unbounded Reflection Loop Anti-Pattern:** Letting an agent repeatedly critique and rewrite outputs without a finite state machine, max-iteration cap, or halt condition risks infinite loops, latency blowups, and runaway token spend.
- **FSM-Governed Self-Reflection with Deterministic Halting:** Models loop transitions explicitly as a finite state machine (FSM) with loop guardrails, quality/stop criteria, and deterministic halting caps.

```mermaid
flowchart LR
    Draft["Generate / Revise Draft"]
    Critique["Self-Reflection / Critique"]
    FSM{"FSM Halt Check<br/>(Pass or Max Steps?)"}
    Final["Deterministic Final Output"]

    Draft --> Critique --> FSM
    FSM -->|"Revise (Within Cap)"| Draft
    FSM -->|"Converged or Cap Reached"| Final

    style FSM fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
    style Final fill:#e8f5e9,stroke:#2e7d32,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Single-Pass Generation | FSM-Bounded Self-Reflection Loop |
| :--- | :--- | :--- |
| **Output Refinement** | One shot; no iterative self-check | Can catch & revise flaws across bounded steps |
| **Loop & Cost Control** | Fixed single call cost | Requires FSM guardrails & step/budget caps to prevent loops |
| **Latency** | Lowest latency | Multi-step critique increases total response time |

---

## Build & Run
```bash
mvn test -f 04-ai-system-design-series/09-self-reflection-agent-loops/pom.xml -Dnet.bytebuddy.experimental=true
```
