# Day 06: Event-Driven AI Pipelines

## Architectural Overview

Document indexing, embedding generation, and enrichment workflows often process bursts asynchronously rather than blocking synchronous user requests:

- **Synchronous / Unbuffered Pipeline Anti-Pattern:** Blocking HTTP callers on multi-step embedding/enrichment jobs or letting bursty events overwhelm downstream workers causes timeouts and drops.
- **Event-Driven AI Pipelines:** Publishes domain/change events (e.g., Kafka/CDC) into decoupled stages with consumer backpressure, retries, and idempotent state updates.

```mermaid
flowchart LR
    Source[("Source / CDC Events")]
    Broker["Event Stream / Kafka<br/>(Backpressure & Partitioning)"]
    Embed["Embedding & Enrichment Worker<br/>(Idempotent Consumer)"]
    Index[("Vector / Search Store")]

    Source --> Broker --> Embed --> Index

    style Broker fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Embed fill:#e8f5e9,stroke:#2e7d32,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Synchronous Request-Driven AI | Event-Driven Async AI Pipeline |
| :--- | :--- | :--- |
| **Burst & Backpressure Handling** | Upstream spikes directly hit inference/DB | Log/queue buffers and absorbs bursts with backpressure |
| **End-to-End Completion Latency** | Immediate result for small single calls | Eventual completion; requires status tracking or webhooks |
| **Idempotency & Replay** | Simpler single-shot execution | Consumers must handle at-least-once delivery & retries |

---

## Build & Run
```bash
mvn test -f 04-ai-system-design-series/06-event-driven-ai-pipelines/pom.xml -Dnet.bytebuddy.experimental=true
```
