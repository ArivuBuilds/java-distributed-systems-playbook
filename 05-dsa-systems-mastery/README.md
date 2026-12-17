# 05 — DSA & Low-Level Systems Mastery Series

Production-grade Java 21 + Spring Boot 3.3.x reference implementations covering systems-focused Data Structures & Algorithms, mechanical sympathy, zero-allocation buffers, state machines, graph/DAG orchestration, caching/routing engines, probabilistic guards, lock-free ring buffers, and storage indexing mechanics.

## 15-Day Architectural Roadmap

| Day | Module / Pattern | Core Architectural Focus | Status |
| :--- | :--- | :--- | :--- |
| **Day 01** | `01-arrays-two-pointers-log-compaction` | Arrays & two pointers: in-place log compaction & deduplication | ✅ Published |
| **Day 02** | `02-two-pointers-buffer-optimization` | Two pointers: dynamic throughput buffer & container optimization | ✅ Published |
| **Day 03** | `03-sliding-window-rate-limiting` | Sliding window: rate limiting windows & max telemetry metrics | ✅ Published |
| **Day 04** | `04-fast-slow-pointer-cycle-detection` | Fast & slow pointers: state transition cycle detection | ✅ Published |
| **Day 05** | `05-monotonic-deque-latency-tracking` | Monotonic stacks & queues: sliding window max latency tracking | ✅ Published |
| **Day 06** | `06-binary-search-keyset-partitions` | Binary search: keyset seek & boundary range partition lookups | ✅ Published |
| **Day 07** | `07-prefix-trie-gateway-routing` | Trees & prefix tries: API Gateway route prefix matching | ✅ Published |
| **Day 08** | `08-heaps-kway-merge-topk` | Heaps & priority queues: distributed K-way log merge & Top-K telemetry | ✅ Published |
| **Day 09** | `09-topological-sort-dag-orchestration` | Graphs & topological sort: service boot & Saga rollback dependency DAGs | ✅ Published |
| **Day 10** | `10-dp-state-machines` | DP & state machines: token replenishment & transaction state models | ✅ Published |
| **Day 11** | `11-dsu-network-partitions` | Disjoint Set Union (DSU): split-brain & network partition detection | ⏳ Planned |
| **Day 12** | `12-system-algorithmic-engines` | System algorithmic engines: LRU/LFU cache & consistent hash ring | ⏳ Planned |
| **Day 13** | `13-probabilistic-bloom-count-min` | Probabilistic data structures: Bloom filters & Count-Min Sketch cache penetration guards | ⏳ Planned |
| **Day 14** | `14-lock-free-ring-buffers` | Lock-free ring buffers: power-of-two bitmasking, sequence barriers & false-sharing avoidance | ⏳ Planned |
| **Day 15** | `15-storage-lsm-btree-indexing` | Storage engine indexing: LSM-Tree leveled compaction vs. B-Tree write/read amplification | ⏳ Planned |

---

## Build & Run All Modules

```bash
mvn clean test -f 05-dsa-systems-mastery/pom.xml -Dnet.bytebuddy.experimental=true
```
