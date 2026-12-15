# Day 07: Prefix Trie (API Gateway Routing)

## Architectural Overview

API gateways and edge proxies evaluate thousands of hierarchical URI patterns (`/api/v1/orders/*`) on every incoming request:

- **Linear Regex List Evaluation Anti-Pattern:** Iterating through an ordered list of compiled regex rules scales linearly (`O(R)`) with route count and risks backtracking latency spikes.
- **Segment Prefix Trie Router (`GatewayRouteTrie`):** Indexes URI path segments in a radix/prefix tree with exact and wildcard fallback resolution in `O(L)` path depth, independent of total registered routes.

```mermaid
flowchart LR
    URI["Incoming Request Path<br/>(/api/v1/policies/123)"]
    Trie["Prefix Trie Traversal<br/>(Exact Segment -> Wildcard Fallback)"]
    Target["Resolved Upstream Handler<br/>(O(L) Path Depth)"]

    URI --> Trie --> Target

    style Trie fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Target fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Segment Prefix Trie (`O(P)`) | Linear Route List / Regex (`O(R * P)`) |
| :--- | :--- | :--- |
| **Lookup Time** | `O(P)` where `P` is path segment count | `O(R * P)` where `R` is total routes |
| **Precedence Control** | Explicit static > wildcard > prefix rules | Dependent on list/rule ordering |
| **Memory Footprint** | Trie nodes per unique path prefix | Flat route list/compiled patterns |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/07-prefix-trie-gateway-routing/pom.xml -Dnet.bytebuddy.experimental=true
```