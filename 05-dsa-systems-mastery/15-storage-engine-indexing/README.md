# Day 15: Storage Engine Indexing (LSM vs. B-Tree)

## Architectural Overview

Choosing between write-optimized and read-optimized storage engines requires quantifying how mutations, range scans, and background compactions amplify disk I/O and storage space:

- **One-Size-Fits-All Indexing Anti-Pattern:** Using in-place B-Tree updates for write-heavy telemetry incurs random I/O and page splits, whereas uncompacted append logs degrade point lookups and waste disk space.
- **LSM Leveled Store vs. Page-Ordered Index Model (`StorageEngineIndexComparison`):** Simulates MemTable flushes, tombstone compaction across levels, and B-Tree page splits while measuring exact **write amplification**, **space amplification**, and **read probes**.

```mermaid
flowchart LR
    Writes["Logical Key-Value Mutations<br/>(Put / Update / Delete Tombstone)"]
    LSM["LSM Leveled Store<br/>(MemTable -> L0..Lk Compaction)"]
    BTree["Page-Ordered Index<br/>(In-Place Update + Page Splits)"]
    Metrics["Amplification Report<br/>(Write Amp, Space Amp, Read Probes)"]

    Writes --> LSM --> Metrics
    Writes --> BTree --> Metrics

    style LSM fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style BTree fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | LSM-Tree (Leveled Compaction) | B-Tree (Page Indexing) |
| :--- | :--- | :--- |
| **Write Path** | Sequential MemTable flushes + background compaction | In-place page updates + node splits on overflow |
| **Read Path** | Probes active buffer + sorted runs/levels (newest wins) | Traverses tree levels to leaf/page |
| **Amplification Focus** | Higher compaction write amplification; bounded space | Higher random page I/O / split cost on heavy writes |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/15-storage-engine-indexing/pom.xml -Dnet.bytebuddy.experimental=true
```