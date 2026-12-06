# Day 01: Arrays & Two Pointers (Log Compaction)

## Architectural Overview

High-throughput log ingestion and event-streaming pipelines accumulate duplicate or superseded records that inflate storage and slow downstream replay:

- **Copy-Heavy Collection Filtering Anti-Pattern:** Allocating temporary lists, maps, or streams on every compaction pass creates young-generation GC churn and latency spikes under burst load.
- **In-Place Two-Pointer Compaction (`LogCompactor`):** Uses read/write array pointers (`O(N)` time, `O(1)` auxiliary space) to compact retained records in place while preserving deterministic ordering and zero extra allocations.

```mermaid
flowchart LR
    Ingest["Raw Log Buffer<br/>(Appended & Superseded Events)"]
    Scan["Read Pointer (r)<br/>Evaluates Retention Predicate"]
    Compact["Write Pointer (w)<br/>In-Place Overwrite (O(1) Space)"]
    Trimmed["Compacted Slice [0..w)<br/>Zero Extra Heap Allocations"]

    Ingest --> Scan -->|"Keep Record"| Compact --> Trimmed
    Scan -.->|"Drop Stale / Duplicate"| Discard["Skipped in Place"]

    style Compact fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Discard fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | In-Place Two-Pointer (`LogCompactor`) | New Collection / Stream Allocation |
| :--- | :--- | :--- |
| **Allocation & GC Churn** | `O(1)` extra space; zero new list/set allocations | Allocates temporary collections/iterators per pass |
| **Mutation Semantics** | Mutates target array in place over `[0, writeIdx)` | Preserves original array non-destructively |
| **Boundary Discipline** | Requires strict `[0, writeIdx)` length & tail handling | Returns a newly sized collection/array directly |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/01-arrays-two-pointers-log-compaction/pom.xml -Dnet.bytebuddy.experimental=true
```