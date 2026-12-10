# Day 05: Monotonic Deque (Sliding Window Max Latency)

## Architectural Overview

Real-time SLA monitors and adaptive circuit breakers need the rolling maximum latency across the last `W` requests or `T` milliseconds without stalling the request thread:

- **Window Re-Scan / Re-Sort Anti-Pattern:** Scanning or sorting all samples inside the active window on every metric update degrades to `O(W)` or `O(W log W)` per event under high QPS.
- **Decreasing Monotonic Deque Tracker (`SlidingWindowMaxLatencyTracker`):** Maintains candidate indices in strictly decreasing latency order, evicting expired front entries and dominated tail entries in `O(1)` amortized time.

```mermaid
flowchart LR
    Metric["New Latency Sample<br/>(index, latencyMicros)"]
    EvictFront["Pop Expired Front<br/>(outside window)"]
    PruneBack["Pop Dominated Tail<br/>(latency <= current)"]
    PeekMax["Front of Deque =<br/>Current Window Max (O(1))"]

    Metric --> EvictFront --> PruneBack --> PeekMax

    style PruneBack fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style PeekMax fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Monotonic Deque (`O(1)` Amortized) | Full-Window Scan / Sort (`O(W)` per Query) |
| :--- | :--- | :--- |
| **Max Query / Update** | `O(1)` amortized push/pop per sample | `O(W)` scan or `O(W log W)` sort per evaluation |
| **Data Structures** | Primitive `long[]` / `int[]` ring buffers | Repeated scans or boxed collections/heaps |
| **Metric Scope** | Monotonic extrema (max/min) over window | Best when full percentiles/histograms are needed |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/05-monotonic-deque-latency-tracking/pom.xml -Dnet.bytebuddy.experimental=true
```