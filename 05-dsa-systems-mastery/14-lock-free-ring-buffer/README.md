# Day 14: Lock-Free Ring Buffers (Bitmasking, Barriers & Padding)

## Architectural Overview

Ultra-low-latency event pipelines and telemetry dispatchers suffer thread-parking jitter and CPU cache invalidation when passing messages through lock-based queues:

- **`BlockingQueue` Lock Contention & False Sharing Anti-Pattern:** Coarse locks serialize producer/consumer threads under spikes, while adjacent `head` and `tail` counters sharing a 64-byte CPU cache line cause false-sharing cache misses.
- **Power-of-Two SPSC Lock-Free Ring Buffer (`LockFreeRingBuffer`):** Uses bitwise index masking (`sequence & mask`), `VarHandle` acquire/release memory ordering, and cache-line padding (`p1..p7` longs) for predictable sub-microsecond handoff.

```mermaid
flowchart LR
    Producer["Single Producer Thread<br/>(Release Store on Tail)"]
    Ring["Power-of-2 Ring Buffer<br/>(sequence & mask + Cache-Line Padding)"]
    Consumer["Single Consumer Thread<br/>(Acquire Load on Tail)"]

    Producer -->|"Offer (No Locks)"| Ring -->|"Poll (Acquire/Release)"| Consumer

    style Ring fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Consumer fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Lock-Free Ring Buffer + Barrier | Coarse Lock / Synchronized Queue |
| :--- | :--- | :--- |
| **Contention Profile** | Lock-free atomic sequence coordination | Blocking lock acquisition on hot path |
| **Slot Addressing** | Bitwise `seq & mask` on power-of-two size | Modulo `%` or linked-node allocations |
| **Design Complexity** | Requires strict sequence & backpressure rules | Simpler API, higher contention under bursts |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/14-lock-free-ring-buffer/pom.xml -Dnet.bytebuddy.experimental=true
```