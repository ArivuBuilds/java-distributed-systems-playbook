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
```

## Module Structure & Code Map

| Era Package | Key Classes | Language & JVM Features Covered |
| :--- | :--- | :--- |
| `era1_java8_to_11` | `PolicyStreamAndOptionalDemo`<br>`ModernHttpAndCollectionsDemo` | Lambdas, Streams (`groupingBy`, `reducing`), `Optional`, `CompletableFuture`, `java.time`, `var`, `List.of`/`Map.of`, `String.strip`, HTTP/2 `HttpClient` |
| `era2_java12_to_17` | `TeeingAndTextBlocksDemo`<br>`DomainDataModelingDemo` | `Collectors.teeing`, Switch Expressions (`yield`), Text Blocks (`"""`), `record` canonical validation, `sealed` interfaces, Pattern Matching for `instanceof` |
| `era3_java18_to_21` | `PatternMatchingStateMachine`<br>`SequencedAndVirtualThreadDemo` | Record Patterns, guarded `switch` (`when`), unnamed patterns (`_`), `SequencedCollection` (`getFirst`/`reversed`), `Executors.newVirtualThreadPerTaskExecutor()` |
| `era4_java22_to_27` | `GatherersAndScopedContextDemo`<br>`CompactHeadersAndLoomPinningDemo` | Stream `Gatherers.windowFixed`, `ScopedValue` structured propagation, JEP 491 pinning-free `synchronized` on virtual threads, 64-bit Compact Object Headers |

## Architectural Trade-offs & Production Pitfalls

| Capability | Architectural Advantage | Production Trade-off & Mitigation |
| :--- | :--- | :--- |
| **Virtual Threads vs. Platform Threads** | Scales to hundreds of thousands of concurrent I/O-bound tasks without 1 MB OS stack overhead. | **Downstream Exhaustion & CPU Contention:** Unbounded virtual threads can overwhelm fixed **HikariCP** database pools (`Connections = (Core Count × 2) + Spindle Count`) or degrade throughput on CPU-bound workloads via carrier scheduling overhead. **Mitigation:** Gate downstream calls with a `Semaphore` bulkhead and keep CPU-heavy loops on bounded platform pools. |
| **`synchronized` Pinning (Java 21 vs. 24+)** | JEP 491 allows virtual threads to unmount inside `synchronized` blocks on Java 24–27. | **Legacy Runtime Risk:** Services still deployed on Java 21 LTS pin carrier threads on blocking I/O inside `synchronized` blocks (legacy JDBC drivers, old loggers). **Mitigation:** Use `ReentrantLock` for codebases targeting Java 21 LTS or audit with `-Djdk.tracePinnedThreads=full`. |
| **Records vs. JPA / Hibernate Entities** | Immutable value semantics, compact canonical constructors, and seamless deconstruction in `switch`. | **ORM Lifecycle Mismatch:** JPA requires mutable no-arg constructors, dirty checking, and lazy proxy subclassing (`final` records break this). **Mitigation:** Restrict `record` types to DTOs, Kafka events, and domain read-models; keep JPA entities as standard classes. |
| **Parallel Streams vs. Sequential Pipelines** | Zero-boilerplate data parallelism over large in-memory arrays via the common `ForkJoinPool`. | **Shared Pool Starvation:** Parallel streams share `ForkJoinPool.commonPool()`; performing blocking network/DB I/O inside `.parallel()` stalls unrelated tasks across the entire JVM. **Mitigation:** Use parallel streams strictly for pure, CPU-bound in-memory transformations (`N > 10,000`). |
| **`ScopedValue` vs. `ThreadLocal`** | Immutable, bounded lifetime context propagation across child virtual threads with zero memory leaks. | **Structural Constraint:** Cannot be mutated mid-scope or inherited by unstructured background threads spawned outside `StructuredTaskScope`. **Mitigation:** Bind correlation/tenant IDs at the ingress boundary (`ScopedValue.where(...).run(...)`) and pass explicit immutable context objects to async workers. |
| **64-Bit Compact Object Headers (Java 27)** | Shrinks object headers from 96–128 bits down to 64 bits, improving CPU L1/L2 cache density and cutting GC frequency. | **Identity Hash & Lock Trade-offs:** Reduces bit width available for inline identity hash codes and biased/thin lock metadata, which can slightly increase lock-inflation overhead under extreme monitor contention. **Mitigation:** Benchmark lock-heavy hot paths with JMH before tuning `-XX:+UseCompactObjectHeaders`. |

## Verification

Requires **JDK 27+** (`maven-enforcer-plugin` enforces `[27,)`):

```bash
mvn clean test -f 01-java-internals-mastery/06-java-evolution-8-to-27/pom.xml
```