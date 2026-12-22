# Day 13: Probabilistic Data Structures (Bloom Filter & Count-Min Sketch)

## Architectural Overview

High-scale read paths face two recurring threats: cache penetration from nonexistent keys hammering the database, and heavy-hitter hot keys exhausting memory if tracked with exact maps:

- **Exact `HashMap` Key Tracking Anti-Pattern:** Storing every seen key and exact frequency counter across hundreds of millions of requests consumes gigabytes of heap and triggers GC stalls.
- **Sub-Linear Probabilistic Guards (`ProbabilisticCacheGuard`):** Pairs a bit-array **Bloom Filter** (rejecting definite misses with zero false negatives) and a **Count-Min Sketch** (estimating heavy-hitter frequencies in fixed kilobytes).

```mermaid
flowchart LR
    Query["Incoming Key Query"]
    Bloom{"Bloom Filter:<br/>Might Exist?"}
    RejectDB["Definite Miss<br/>(Skip DB Lookup)"]
    Sketch["Count-Min Sketch<br/>(Increment & Estimate Frequency)"]
    Store["Cache / Storage Lookup"]

    Query --> Bloom
    Bloom -.->|"No (0% False Negative)"| RejectDB
    Bloom -->|"Yes"| Sketch --> Store

    style Bloom fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style RejectDB fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Probabilistic Guards (Bloom + CMS) | Exact Sets & Exact Frequency Maps |
| :--- | :--- | :--- |
| **Memory Footprint** | Fixed compact bit/counter arrays | Grows with distinct keys / cardinality |
| **Error Semantics** | Zero false negatives on Bloom; `>= true` on CMS | Exact answers without approximation error |
| **Best Fit** | Penetration filtering, heavy-hitter signals | Exact point/set membership or billing counts |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/13-probabilistic-cache-guards/pom.xml -Dnet.bytebuddy.experimental=true
```