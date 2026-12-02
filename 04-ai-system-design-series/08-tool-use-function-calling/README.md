# Day 08: Tool Use and Function Calling

## Architectural Overview

Allowing an LLM to invoke external APIs or actions turns text generation into side-effecting execution, requiring strict schemas, validation, and time/step limits:

- **Unvalidated / Unbounded Tool Execution Anti-Pattern:** Passing unvalidated model arguments straight to external tools or letting tool calls run without timeout budgets risks malformed calls, runaway retries, or unintended actions.
- **Governed Tool Use & Function Calling:** Enforces structured JSON schemas for tool inputs/outputs, validates arguments before execution, and applies per-call/per-turn timeout budgets.

```mermaid
flowchart LR
    LLM["LLM Tool Call<br/>(Structured JSON)"]
    Validator["Schema & Argument Validator<br/>+ Timeout Budget"]
    Tool["External Tool / Service"]
    Result["Tool Output -> LLM"]

    LLM --> Validator
    Validator -->|"Valid & Within Budget"| Tool --> Result --> LLM
    Validator -.->|"Schema / Timeout Error"| Result

    style Validator fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
    style Tool fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Direct / Loose Tool Invocation | Schema-Validated Tool Calling + Timeout Budgets |
| :--- | :--- | :--- |
| **Safety & Input Reliability** | Prone to malformed payloads & unexpected failures | Catches invalid arguments early with clear error feedback |
| **Latency Predictability** | Slow or hung tools can stall agent turns | Timeout budgets bound waiting per tool & overall turn |
| **Schema Maintenance** | Quick to wire up initially | Requires keeping JSON schemas aligned with tool contracts |

---

## Build & Run
```bash
mvn test -f 04-ai-system-design-series/08-tool-use-function-calling/pom.xml -Dnet.bytebuddy.experimental=true
```
