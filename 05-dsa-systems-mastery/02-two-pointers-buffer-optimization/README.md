# Day 02: Two Pointers (Dynamic Throughput Buffer)

## Architectural Overview

Sizing dynamic throughput buffers and bounding payload/latency envelopes across high-volume event streams requires evaluating candidate windows without saturating CPU or heap allocations:

- **Nested Window Enumeration Anti-Pattern:** Scanning every `[left, right]` range pair in `O(N^2)` stalls hot-path batch schedulers and throughput estimators as sample counts scale into tens of thousands of records.
- **Converging & Sliding Two-Pointer Optimizer (`ThroughputBufferOptimizer`):** Advances boundary pointers monotonically in `O(N)` time and `O(1)` auxiliary space (`com.arivubuilds.dsa`) to compute optimal throughput buffer capacities and bounded-cost/latency windows.

```mermaid
flowchart LR
    Samples["Ordered Telemetry / Buffer Samples<br/>(Throughput / Latency / Capacity)"]
    Pointers["Two-Pointer Engine (L & R)<br/>Monotonic Window Adjustment"]
    Envelope["Optimal Buffer Window<br/>(Max Throughput / Bounded SLA)"]

    Samples --> Pointers -->|"O(N) Linear Scan"| Envelope
    Pointers -.->|"Tighten / Expand Bound"| Pointers

    style Pointers fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Envelope fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Brute-Force Window Scan (O(N^2)) | Two-Pointer Buffer Optimizer (O(N)) |
| :--- | :--- | :--- |
| **Time Complexity** | Quadratic growth on large sample windows | Single-pass linear O(N) pointer movement |
| **Memory & GC Overhead** | Frequent slice/collection allocations | O(1) auxiliary primitive state; zero extra allocations |
| **Input Preconditions** | Works on arbitrary unsorted data | Requires monotonic structure or sorted window bounds |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/02-two-pointers-buffer-optimization/pom.xml -Dnet.bytebuddy.experimental=true
```