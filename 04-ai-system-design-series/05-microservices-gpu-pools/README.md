# Day 05: Microservices and GPU Pools

## Architectural Overview

Scaling inference workloads across heterogeneous hardware requires separating general microservices from specialized GPU pools and protecting memory/compute capacity under bursts:

- **Single Shared Pool / Unbounded Batching Anti-Pattern:** Mixing general traffic with GPU-heavy inference or letting unthrottled requests saturate KV-cache/memory causes tail-latency spikes and OOMs.
- **Microservices + Specialized GPU Pools:** Routes workloads across heterogeneous GPU/node pools with KV-cache-aware admission/rate limits and isolated batch bulkheads.

```mermaid
flowchart LR
    Router["Traffic & Admission Router<br/>(KV-Cache & Rate Guard)"]
    BatchBulkhead["Batch Bulkhead Queue"]
    PoolA["GPU Pool A<br/>(High-Throughput / Batch)"]
    PoolB["GPU Pool B<br/>(Low-Latency / Specialized)"]

    Router --> BatchBulkhead --> PoolA
    Router --> PoolB

    style Router fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
    style PoolA fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style PoolB fill:#e8f5e9,stroke:#2e7d32,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Uniform / Shared Inference Nodes | Heterogeneous GPU Pools + KV/Batch Guardrails |
| :--- | :--- | :--- |
| **Hardware Utilization & Cost** | Can over-provision expensive GPUs for light tasks | Matches model/workload profiles to appropriate hardware |
| **Tail Latency Under Load** | Susceptible to KV-cache saturation & queue spikes | Protects latency via admission limits & batch isolation |
| **Scheduling & Routing Complexity** | Simple round-robin load balancing | Needs pool-aware routing, capacity signals & scaling rules |

---

## Build & Run
```bash
mvn test -f 04-ai-system-design-series/05-microservices-gpu-pools/pom.xml -Dnet.bytebuddy.experimental=true
```
