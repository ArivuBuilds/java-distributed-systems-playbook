# Java & Distributed Systems Playbook

An enterprise-grade architecture and code playbook covering JVM internals, Java 8–27 language & runtime evolution, SOLID OO design, resilient microservices patterns, edge API architecture, high-scale LLM infrastructure, and mechanical-sympathy systems DSA.

Maintained by: **Arivumani A** ([`@ArivuBuilds (X)`](https://x.com/ArivuBuilds) | [`@ArivuBuilds (LinkedIn)`](https://www.linkedin.com/in/arivubuilds/))

---

## Repository Architecture & Modules

- **[`01-java-internals-mastery/`](01-java-internals-mastery/)** — **Module 01 :: Java Internals & OO Design Mastery** (JMM, AQS, lock-free algorithms, cache-line padding, Java 8–27 evolution & Project Loom, and 7-day SOLID mastery)
- **[`02-microservices-patterns-series/`](02-microservices-patterns-series/)** — **Module 02 :: Microservices Architecture Patterns** (12-Day Distributed Systems Series: Gateway, Discovery, BFF, Resilience4j, CQRS, Outbox CDC, Saga, Service Mesh, Strangler Fig)
- **[`03-api-architecture-series/`](03-api-architecture-series/)** — **Module 03 :: Enterprise API Architecture** (12-Day API Protocols & Edge Series: REST, GraphQL, gRPC/Protobuf, WebSockets, Webhooks, SSE, Cursor Pagination, Redis Rate Limiting, Idempotency, OAuth2/JWT)
- **[`04-ai-system-design-series/`](04-ai-system-design-series/)** — **Module 04 :: AI System Design & LLM Infrastructure** (9-Day Production AI Series: ONNX Runtime, Model Gateways, Hybrid RAG, SSE, GPU Pools, Event-Driven Pipelines, Serverless, Tool Calling, Agent Loops)
- **[`05-dsa-systems-mastery/`](05-dsa-systems-mastery/)** — **Module 05 :: DSA & Low-Level Systems Mastery** (15-Day Systems DSA Series: log compaction, ring buffers, monotonic queues, prefix tries, state engines, and storage/probabilistic internals)

---

## Module 01 :: Java Internals & OO Design Mastery (7/7 Completed)

- [x] [**Day 01:** `01-memory-model`](01-java-internals-mastery/01-memory-model/) — Java Memory Model (JMM), `volatile`, and happens-before guarantees
- [x] [**Day 02:** `02-locks-and-aqs`](01-java-internals-mastery/02-locks-and-aqs/) — `ReentrantLock`, dual `Condition` queues, and concurrency building blocks
- [x] [**Day 03:** `03-aqs-internals`](01-java-internals-mastery/03-aqs-internals/) — AbstractQueuedSynchronizer (AQS) state alignment, CAS loops, and FIFO wait-queues
- [x] [**Day 04:** `04-lock-free-primitives`](01-java-internals-mastery/04-lock-free-primitives/) — Lock-free FIFO queues with Java 9+ `VarHandle` CAS atomic operations
- [x] [**Day 05:** `05-false-sharing-padding`](01-java-internals-mastery/05-false-sharing-padding/) — L1/L2/L3 64-byte cache-line alignment, `@Contended`, and mechanical sympathy
- [x] [**Day 06:** `06-java-evolution-8-to-27`](01-java-internals-mastery/06-java-evolution-8-to-27/) — Java Language & JVM Evolution (Java 8 → 27): functional pipelines, records & sealed types, Virtual Threads, Stream Gatherers, `ScopedValue`, JEP 491 pinning-free `synchronized`, and 64-bit Compact Object Headers
- [x] [**Day 07:** `07-solid-design-principles`](01-java-internals-mastery/07-solid-design-principles/) — 7-Day Enterprise SOLID Masterclass (`p01_overview` through `p07_capstone`) with Spring Boot dynamic strategy registries and hexagonal ports

---

## Module 02 :: Microservices Architecture Patterns (12/12 Completed)

- [x] [**Day 01:** API Gateway Pattern](02-microservices-patterns-series/01-api-gateway-pattern/) — Ingress routing, path predicates, header filters, and SSL termination
- [x] [**Day 02:** Service Discovery & Registry Pattern](02-microservices-patterns-series/02-service-discovery-registry-pattern/) — Dynamic routing proxy and service discovery (`01-legacy-monolith`, `02-strangler-routing-proxy`, `03-modern-order-service`)
- [x] [**Day 03:** Backend for Frontend (BFF) Pattern](02-microservices-patterns-series/03-backend-for-frontend-pattern/) — Client-tailored payload aggregation and parallel fan-out
- [x] [**Day 04:** Circuit Breaker & Fallback Pattern](02-microservices-patterns-series/04-circuit-breaker-pattern/) — Resilience4j Closed/Open/Half-Open state machines and fallback degradation
- [x] [**Day 05:** Bulkhead Isolation Pattern](02-microservices-patterns-series/05-bulkhead-isolation-pattern/) — Thread-pool vs. Semaphore concurrency isolation preventing cascading failures
- [x] [**Day 06:** Retry & Exponential Backoff Pattern](02-microservices-patterns-series/06-retry-exponential-backoff-pattern/) — Exponential backoff with decorrelated jitter against thundering-herd retries
- [x] [**Day 07:** Database-per-Service Pattern](02-microservices-patterns-series/07-database-per-service-pattern/) — Bounded-context persistence isolation and API-driven data federation
- [x] [**Day 08:** CQRS Projection Pattern](02-microservices-patterns-series/08-cqrs-projection-pattern/) — Command-Query Responsibility Segregation with async denormalized read views
- [x] [**Day 09:** Transactional Outbox & CDC Pattern](02-microservices-patterns-series/09-transactional-outbox-pattern/) — Dual-write elimination via atomic Outbox table, Debezium CDC, and Kafka
- [x] [**Day 10:** Saga Orchestration Pattern](02-microservices-patterns-series/10-saga-orchestration-pattern/) — Distributed Saga orchestration with deterministic LIFO compensating actions
- [x] [**Day 11:** Sidecar & Service Mesh Pattern](02-microservices-patterns-series/11-sidecar-service-mesh-pattern/) — Envoy L7 traffic interception, mutual TLS (mTLS), and zero-code observability
- [x] [**Day 12:** Strangler Fig Pattern](02-microservices-patterns-series/12-strangler-fig-pattern/) — Incremental zero-downtime monolith migration via edge gateway routing

---

## Module 03 :: Enterprise API Architecture (12/12 Completed)

- [x] [**Day 01:** RESTful Resource Modeling](03-api-architecture-series/01-rest-resource-modeling/) — RFC 7807/9457 `ProblemDetail`, URI nouns vs. verbs, HTTP semantics
- [x] [**Day 02:** GraphQL Query Complexity](03-api-architecture-series/02-graphql-query-complexity/) — DoS mitigation, query depth limiting, `@BatchMapping` N+1 resolution
- [x] [**Day 03:** gRPC & Protobuf Multiplexing](03-api-architecture-series/03-grpc-protobuf-multiplexing/) — Proto3 contracts, HTTP/2 multiplexing, unary & streaming RPCs
- [x] [**Day 04:** WebSockets STOMP Messaging](03-api-architecture-series/04-websocket-bidirectional-events/) — Full-duplex TCP streams, in-memory broker, session interceptors
- [x] [**Day 05:** Webhooks HMAC Security](03-api-architecture-series/05-webhooks-hmac-verification/) — HMAC-SHA256 signature verification, timing attack & replay defense
- [x] [**Day 06:** Server-Sent Events (SSE)](03-api-architecture-series/06-sse-unidirectional-streaming/) — Unidirectional reactive streaming, backpressure buffer, `Last-Event-ID`
- [x] [**Day 07:** Keyset & Cursor Pagination](03-api-architecture-series/07-api-pagination-cursor-seek/) — $O(1)$ cursor seeking vs. high-offset degradation (`LIMIT/OFFSET`)
- [x] [**Day 08:** Distributed Rate Limiting](03-api-architecture-series/08-rate-limiting-redis-token-bucket/) — Token Bucket vs. Sliding Window counters via Redis Lua scripts
- [x] [**Day 09:** Idempotency Keys](03-api-architecture-series/09-idempotency-keys-deduplication/) — Distributed mutation locks, payload hashing, 24-hour deduplication
- [x] [**Day 10:** API Versioning Strategies](03-api-architecture-series/10-api-versioning-content-negotiation/) — URI path vs. custom header vs. vendor MIME content negotiation
- [x] [**Day 11:** OAuth 2.0 & JWT Security](03-api-architecture-series/11-oauth2-jwt-revocation-blacklist/) — Stateless RS256 validation vs. fast-path Redis token blacklist
- [x] [**Day 12:** API Gateway & Edge Ingress](03-api-architecture-series/12-api-gateway-edge-ingress/) — Reverse proxy routing, W3C TraceContext propagation, circuit breakers

---

## Module 04 :: AI System Design & LLM Infrastructure (9/9 Completed)

- [x] [**Day 01:** Monolithic AI Architectures](04-ai-system-design-series/01-monolithic-ai-onnx-runtime/) — In-process ONNX Runtime & Semaphore bulkhead
- [x] [**Day 02:** Client-Server and Model Gateways](04-ai-system-design-series/02-client-server-model-gateway/) — vLLM, SGLang, TensorRT-LLM decoupling
- [x] [**Day 03:** Layered RAG Architecture](04-ai-system-design-series/03-layered-rag-architecture/) — Semantic chunking, Hybrid RRF, Cross-Encoder scale
- [x] [**Day 04:** MVC in AI Applications](04-ai-system-design-series/04-mvc-in-ai-applications/) — Tool schemas, SSE streams, orchestrators
- [x] [**Day 05:** Microservices and GPU Pools](04-ai-system-design-series/05-microservices-gpu-pools/) — Heterogeneous node pools, KV-cache rate limits
- [x] [**Day 06:** Event-Driven AI Pipelines](04-ai-system-design-series/06-event-driven-ai-pipelines/) — Async Kafka/CDC embeddings and backpressure
- [x] [**Day 07:** Serverless AI & Cold Starts](04-ai-system-design-series/07-serverless-ai-cold-starts/) — Warm GPU pools, weight streaming via Firecracker
- [x] [**Day 08:** Tool Use and Function Calling](04-ai-system-design-series/08-tool-use-function-calling/) — Structured JSON schemas, timeout budgets
- [x] [**Day 09:** Self-Reflection and Agent Loops](04-ai-system-design-series/09-self-reflection-agent-loops/) — Infinite-loop guardrails, FSM, deterministic halting

---

## Module 05 :: DSA & Low-Level Systems Mastery (15/15 Completed)

- [x] [**Day 01:** Arrays & Two Pointers (Log Compaction)](05-dsa-systems-mastery/01-arrays-two-pointers-log-compaction/) — In-place log compaction & deduplication
- [x] [**Day 02:** Two Pointers (Dynamic Throughput Buffer)](05-dsa-systems-mastery/02-two-pointers-buffer-optimization/) — Dynamic throughput buffer & container optimization
- [x] [**Day 03:** Sliding Window (Rate Limiting Windows)](05-dsa-systems-mastery/03-sliding-window-rate-limiting/) — Rate limiting windows & max telemetry metrics
- [x] [**Day 04:** Fast & Slow Pointers (Cycle Detection)](05-dsa-systems-mastery/04-fast-slow-pointer-cycle-detection/) — State transition cycle detection
- [x] [**Day 05:** Monotonic Stacks & Queues (Latency Tracking)](05-dsa-systems-mastery/05-monotonic-deque-latency-tracking/) — Sliding window max latency tracking
- [x] [**Day 06:** Binary Search (Keyset Partitions)](05-dsa-systems-mastery/06-binary-search-keyset-partitions/) — Keyset seek & boundary range partition lookups
- [x] [**Day 07:** Trees & Prefix Tries (Gateway Routing)](05-dsa-systems-mastery/07-prefix-trie-gateway-routing/) — API Gateway route prefix matching
- [x] [**Day 08:** Heaps & Priority Queues (K-Way Log Merge)](05-dsa-systems-mastery/08-heaps-kway-merge-topk/) — Distributed K-way log merge & Top-K telemetry
- [x] [**Day 09:** Graphs & Topological Sort (DAG Orchestration)](05-dsa-systems-mastery/09-topological-sort-dag-orchestration/) — Service boot & Saga rollback dependency DAGs
- [x] [**Day 10:** DP & State Machines (Token Lifecycle)](05-dsa-systems-mastery/10-dp-state-machines-token-lifecycle/) — Token replenishment & transaction state models
- [x] [**Day 11:** Disjoint Set Union (Network Partitions)](05-dsa-systems-mastery/11-dsu-network-partition-detection/) — Split-brain & network partition detection
- [x] [**Day 12:** System Algorithmic Engines (LRU/LFU & Consistent Hash)](05-dsa-systems-mastery/12-system-algorithmic-engines/) — LRU/LFU cache, Consistent Hash ring
- [x] [**Day 13:** Probabilistic Data Structures (Cache Guards)](05-dsa-systems-mastery/13-probabilistic-cache-guards/) — Bloom filters & Count-Min Sketch cache penetration guards
- [x] [**Day 14:** Lock-Free Ring Buffers (Disruptor Mechanics)](05-dsa-systems-mastery/14-lock-free-ring-buffer/) — Power-of-two bitmasking, sequence barriers & false-sharing avoidance
- [x] [**Day 15:** Storage Engine Indexing (LSM-Tree vs. B-Tree)](05-dsa-systems-mastery/15-storage-engine-indexing/) — LSM-Tree leveled compaction vs. B-Tree write/read amplification

---

## Building & Verifying the Reactor

Requires **JDK 27+** (`maven-enforcer-plugin` enforces `[27,)` for `06-java-evolution-8-to-27`):

```bash
mvn clean test -Dnet.bytebuddy.experimental=true
```