# Day 06: Java Language & JVM Evolution (Java 8 → 27)

## Architectural Overview

Across major LTS and feature releases from **Java 8** through **Java 27**, the JVM and core language evolved from verbose imperative object graphs toward **data-oriented domain modeling**, **lightweight heap-scheduled concurrency (Project Loom)**, and **compact 64-bit runtime object layouts**:

- **Era 1 & 2 — Functional Pipelines & Data-Oriented Modeling (Java 8 → 17):** Lambdas, Streams, `Optional`, and `java.time` modernized collection processing, while immutable `Records`, `Sealed` interfaces, Text Blocks, and Switch Expressions turned domain state machines into compiler-checked algebraic data types.
- **Era 3 — Virtual Threads & Exhaustive Pattern Matching (Java 18 → 21):** Virtual threads decouple HTTP/I/O concurrency from 1 MB OS kernel stacks by unmounting blocked tasks onto the heap, while Record Patterns and guarded `switch` statements eliminate runtime type-cast boilerplate.
- **Era 4 — Pinning-Free Loom, Scoped Context & Compact Headers (Java 22 → 27):** Stream Gatherers (`Gatherers.windowFixed`) enable bounded batch chunking, `ScopedValue` replaces leak-prone `ThreadLocal` carriers, JEP 491 eliminates `synchronized` carrier-thread pinning, and 64-bit Compact Object Headers (default in Java 27) reduce heap overhead by 10–20%.

```mermaid
flowchart LR
    E1["Era 1 (Java 8–11)<br/>Lambdas, Streams, Optional,<br/>var, HTTP/2 Client"]
    E2["Era 2 (Java 12–17)<br/>Records, Sealed Types,<br/>Switch Expr, Text Blocks"]
    E3["Era 3 (Java 18–21)<br/>Virtual Threads, Record Patterns,<br/>Sequenced Collections"]
    E4["Era 4 (Java 22–27)<br/>Stream Gatherers, ScopedValue,<br/>Pinning-Free Sync, 64B Headers"]

    E1 -->|"Data-Oriented Types"| E2
    E2 -->|"Heap-Scheduled Concurrency"| E3
    E3 -->|"Zero-Leak Context & Compact Heap"| E4

    style E1 fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style E2 fill:#e8f5e9,stroke:#2e7d32,stroke-width:2px
    style E3 fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
    style E4 fill:#f3e5f5,stroke:#6a1b9a,stroke-width:2px