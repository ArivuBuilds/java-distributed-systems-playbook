# Day 06: Binary Search (Keyset Seek & Partitions)

## Architectural Overview

Paginating across large sorted event logs and routing range queries to storage partitions breaks down when services rely on linear scans or SQL `OFFSET` pagination:

- **Deep `OFFSET` & Linear Partition Scan Anti-Pattern:** Skipping `N` rows via linear scan or `OFFSET` forces storage engines to read and discard discarded records, degrading latency linearly with depth.
- **Keyset Binary Search & Partition Locator (`KeysetPartitionSearcher`):** Uses lower/upper-bound binary search (`O(log N)`) to seek directly to cursor keys and resolve exact partition boundaries.

```mermaid
flowchart LR
    Query["Seek Cursor / Range Bound<br/>(targetKey)"]
    Bisect["Binary Search Partition Index<br/>(Lower / Upper Bound)"]
    Slice["Direct Keyset Slice<br/>(O(log N) Seek, Zero Offset Scan)"]

    Query --> Bisect --> Slice

    style Bisect fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Slice fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Binary Search (`O(log N)`) | Linear Scan (`O(N)`) |
| :--- | :--- | :--- |
| **Lookup Time** | `O(log N)` comparisons | `O(N)` comparisons |
| **Extra Memory** | `O(1)` primitive index state | `O(1)` auxiliary space |
| **Input Requirement** | Requires sorted / monotonic ordering | Works on unsorted data, slower at scale |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/06-binary-search-keyset-partitions/pom.xml -Dnet.bytebuddy.experimental=true
```