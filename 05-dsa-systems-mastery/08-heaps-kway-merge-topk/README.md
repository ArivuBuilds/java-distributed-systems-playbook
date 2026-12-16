# Day 08: Heaps & Priority Queues (K-Way Merge & Top-K)

## Architectural Overview

Distributed log aggregators and telemetry rankers must merge `K` sorted partition streams and extract Top-K heavy hitters without loading entire datasets into RAM:

- **Concatenate-and-Sort Anti-Pattern:** Collecting all `N` events across `K` partitions into one list and sorting requires `O(N)` memory and `O(N log N)` time, risking `OutOfMemoryError` on large streams.
- **Bounded Min-Heap Stream Engine (`HeapStreamEngine`):** Maintains a `K`-element frontier heap to merge sorted iterators in `O(N log K)` time and track Top-K elements in `O(K)` memory.

```mermaid
flowchart LR
    Streams["K Sorted Partition Streams"]
    Heap["Bounded Min-Heap<br/>(Size <= K Frontier)"]
    Output["Globally Ordered Stream /<br/>Top-K Heavy Hitters"]

    Streams -->|"Poll Next Head"| Heap -->|"Emit Min / Retain Top-K"| Output

    style Heap fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Output fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Bounded Heap (`O(N log K)`) | Full-Dataset Sort (`O(N log N)`) |
| :--- | :--- | :--- |
| **Memory Bound** | `O(K)` active cursors or Top-`K` items | `O(N)` full buffered dataset |
| **Time Complexity** | `O(N log K)` streaming / bounded Top-`K` | `O(N log N)` across all elements |
| **Streaming Suitability** | Naturally suited to incremental / stream sources | Requires materializing full batch first |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/08-heaps-kway-merge-topk/pom.xml -Dnet.bytebuddy.experimental=true
```