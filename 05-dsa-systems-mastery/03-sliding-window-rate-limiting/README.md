# Day 03: Sliding Window (Rate Limiting & Telemetry)

## Architectural Overview

Protecting multi-tenant API gateways and downstream dependencies requires accurate request throttling across rolling time intervals without boundary-burst loopholes:

- **Fixed-Window Counter Anti-Pattern:** Resetting counters on fixed minute boundaries allows `2x` burst spikes across window edges, overwhelming downstream connection pools.
- **Rolling Sliding-Window Telemetry Limiter (`SlidingWindowTelemetryLimiter`):** Evicts timestamps older than `now - windowNanos` and enforces strict request quotas per tenant in bounded memory.

```mermaid
flowchart LR
    Request["Incoming Tenant Request<br/>(timestampNanos)"]
    Evict["Evict Expired Entries<br/>(< now - windowNanos)"]
    Check{"Active Count < Limit?"}
    Allow["Permit & Record Timestamp"]
    Reject["Reject (429 Backpressure)"]

    Request --> Evict --> Check
    Check -->|"Yes"| Allow
    Check -.->|"No"| Reject

    style Evict fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Reject fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Fixed-Capacity Sliding Window | Unbounded Timestamp Log |
| :--- | :--- | :--- |
| **Memory Footprint** | Bounded by configured ring capacity | Grows with traffic volume until pruned |
| **Window Accuracy** | Exact over `[now - window, now]` up to capacity | Exact over full retained history if unpruned |
| **Burst / Capacity Cap** | Explicit quota & ring bound prevent runaway growth | Risk of heap pressure under sustained bursts |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/03-sliding-window-rate-limiting/pom.xml -Dnet.bytebuddy.experimental=true
```