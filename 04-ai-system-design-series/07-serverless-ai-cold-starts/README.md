# Day 07: Serverless AI & Cold Starts

## Architectural Overview

Scale-to-zero and serverless inference reduce idle compute spend for spiky AI workloads, but loading large model weights into memory or microVMs introduces cold-start latency:

- **Unmitigated Cold-Start Anti-Pattern:** Serving latency-sensitive requests from cold weight loads or unpooled microVMs without pre-warming or fallback causes severe startup delays.
- **Warm Pools & Weight Streaming:** Combines warm GPU/worker pools, fast weight loading/streaming (such as Firecracker snapshot/weight streaming), and bounded cold-start budgets.

```mermaid
flowchart LR
    Req["Inference Request"]
    PoolCheck{"Warm Worker<br/>Available?"}
    Warm["Warm GPU / Worker Pool"]
    Cold["Fast Weight Streaming /<br/>MicroVM Startup"]
    Resp["Inference Response"]

    Req --> PoolCheck
    PoolCheck -->|"Yes"| Warm --> Resp
    PoolCheck -->|"No"| Cold --> Resp

    style Warm fill:#e8f5e9,stroke:#2e7d32,stroke-width:2px
    style Cold fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Always-On Dedicated Capacity | Serverless / Warm Pool + Fast Weight Loading |
| :--- | :--- | :--- |
| **Idle Cost Efficiency** | Pays for provisioned capacity even during lulls | Scales down idle capacity to save cost on spiky traffic |
| **Cold-Start Latency** | Avoids model/VM cold starts | Cold starts still occur on scale-out spikes despite optimizations |
| **Warm-Pool Sizing** | Fixed capacity planning | Requires tuning warm floor vs. scale-to-zero savings |

---

## Build & Run
```bash
mvn test -f 04-ai-system-design-series/07-serverless-ai-cold-starts/pom.xml -Dnet.bytebuddy.experimental=true
```
