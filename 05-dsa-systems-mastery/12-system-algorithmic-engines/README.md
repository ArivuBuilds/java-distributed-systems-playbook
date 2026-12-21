# Day 12: System Algorithmic Engines (LRU/LFU & Consistent Hash)

## Architectural Overview

Distributed caching layers and partitioned storage routers must bound memory via deterministic eviction while minimizing key remapping when cluster nodes scale in or out:

- **Modulo Hashing (`hash(key) % N`) & Scan Eviction Anti-Pattern:** Adding or removing one node remaps nearly `100%` of keys (triggering cache stampedes), while scanning entries for eviction blocks hot reads.
- **O(1) LRU/LFU Caches & Virtual-Node Consistent Hash Ring (`SystemAlgorithmicEngines`):** Combines hash maps with doubly linked lists/frequency buckets for `O(1)` eviction and places virtual nodes on a `TreeMap` ring for balanced, low-churn routing.

```mermaid
flowchart LR
    Key["Incoming Key Lookup / Write"]
    Ring["Consistent Hash Ring<br/>(Virtual Nodes via TreeMap)"]
    Cache["Node Cache Engine<br/>(O(1) LRU / LFU Eviction)"]
    Result["Target Shard & Cached Value"]

    Key --> Ring --> Cache --> Result

    style Ring fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Cache fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | LRU / LFU + Consistent Hash Ring | Naive Map + Modulo (`key % N`) |
| :--- | :--- | :--- |
| **Scale-Out Churn** | Only adjacent virtual-node arcs remap | Up to `~N-1 / N` of keys can shift |
| **Eviction Semantics** | Explicit `O(1)` recency (LRU) or frequency (LFU) | Unbounded growth or coarse/linear eviction |
| **Load Distribution** | Tunable via virtual node count per node | Tied directly to raw physical node count |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/12-system-algorithmic-engines/pom.xml -Dnet.bytebuddy.experimental=true
```