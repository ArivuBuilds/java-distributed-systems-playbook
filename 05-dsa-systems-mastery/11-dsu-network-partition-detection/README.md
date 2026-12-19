# Day 11: Disjoint Set Union (Split-Brain & Network Partitions)

## Architectural Overview

Distributed clusters experiencing asymmetric network links must rapidly determine connected components and whether a node group retains majority quorum:

- **Full-Graph BFS/DFS Per Heartbeat Anti-Pattern:** Re-traversing the entire cluster adjacency graph on every link change adds `O(V + E)` overhead during unstable network flaps.
- **Union-Find with Path Compression & Union-by-Size (`PartitionUnionFind`):** Tracks dynamic cluster connectivity and component sizes in near-constant `O(alpha(N))` amortized time to guard against split-brain writes.

```mermaid
flowchart LR
    Links["Active Cluster Heartbeats<br/>(Node A <-> Node B)"]
    DSU["Disjoint Set Union<br/>(Path Compression + Size Tracking)"]
    Quorum{"Component Size > N / 2?"}
    Primary["Quorum Majority Partition<br/>(Writes Permitted)"]
    Fence["Minority Partition<br/>(Fenced / Read-Only)"]

    Links --> DSU --> Quorum
    Quorum -->|"Yes"| Primary
    Quorum -.->|"No"| Fence

    style DSU fill:#e3f2fd,stroke:#1565c0,stroke-width:2px
    style Fence fill:#fff3e0,stroke:#ef6c00,stroke-width:2px
```

---

## Key Trade-offs

| Dimension | Disjoint Set Union (`O(α(N))`) | Full Graph Traversal (`O(V + E)`) |
| :--- | :--- | :--- |
| **Dynamic Connectivity** | Near-constant amortized `find` / `union` | Re-traverses edges on each full query |
| **Link Removal / Drops** | Requires rebuild from active links/snapshot | Can recompute directly from current graph |
| **Memory Footprint** | Compact `int[]` parent & size arrays | Adjacency lists / traversal queues |

---

## Build & Run
```bash
mvn test -f 05-dsa-systems-mastery/11-dsu-network-partition-detection/pom.xml -Dnet.bytebuddy.experimental=true
```