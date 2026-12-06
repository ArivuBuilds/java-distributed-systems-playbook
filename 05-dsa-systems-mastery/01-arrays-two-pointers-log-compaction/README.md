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