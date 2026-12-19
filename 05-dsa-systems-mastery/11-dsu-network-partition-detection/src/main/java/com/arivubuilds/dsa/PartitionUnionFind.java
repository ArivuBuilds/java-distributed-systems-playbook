package com.arivubuilds.dsa;

import java.util.List;
import java.util.Objects;

/**
 * Disjoint Set Union (Union-Find) with path compression and union by component size for tracking
 * dynamic cluster reachability, majority quorum thresholds, and split-brain partition conditions.
 */
public final class PartitionUnionFind {

    private final int[] parent;
    private final int[] componentSize;
    private int componentCount;
    private int largestComponentSize;

    public record Link(int nodeA, int nodeB) {
    }

    public record ClusterHealth(
            int totalNodes,
            int componentCount,
            int largestComponentSize,
            int majorityQuorumRequired,
            boolean hasMajorityComponent,
            boolean splitBrainRisk
    ) {
    }

    public PartitionUnionFind(int nodeCount) {
        if (nodeCount <= 0) {
            throw new IllegalArgumentException("nodeCount must be positive, got: " + nodeCount);
        }
        this.parent = new int[nodeCount];
        this.componentSize = new int[nodeCount];
        this.componentCount = nodeCount;
        this.largestComponentSize = 1;

        for (int i = 0; i < nodeCount; i++) {
            this.parent[i] = i;
            this.componentSize[i] = 1;
        }
    }

    /**
     * Reconstructs a fresh {@link PartitionUnionFind} from a node count and current active links,
     * which is the safest way to re-evaluate partitions after link failures or heals.
     */
    public static PartitionUnionFind fromActiveLinks(int nodeCount, List<Link> activeLinks) {
        Objects.requireNonNull(activeLinks, "activeLinks must not be null");
        PartitionUnionFind dsu = new PartitionUnionFind(nodeCount);
        for (Link link : activeLinks) {
            Objects.requireNonNull(link, "link must not be null");
            dsu.union(link.nodeA(), link.nodeB());
        }
        return dsu;
    }

    /**
     * Finds the representative root of {@code node} with path halving/compression.
     */
    public int find(int node) {
        validateNode(node);
        int curr = node;
        while (parent[curr] != curr) {
            parent[curr] = parent[parent[curr]];
            curr = parent[curr];
        }
        return curr;
    }

    /**
     * Connects {@code nodeA} and {@code nodeB} using union by component size.
     *
     * @return {@code true} if the two nodes belonged to distinct components and were merged
     */
    public boolean union(int nodeA, int nodeB) {
        int rootA = find(nodeA);
        int rootB = find(nodeB);
        if (rootA == rootB) {
            return false;
        }

        if (componentSize[rootA] < componentSize[rootB]) {
            int tmp = rootA;
            rootA = rootB;
            rootB = tmp;
        }

        parent[rootB] = rootA;
        componentSize[rootA] += componentSize[rootB];
        if (componentSize[rootA] > largestComponentSize) {
            largestComponentSize = componentSize[rootA];
        }
        componentCount--;
        return true;
    }

    public boolean areConnected(int nodeA, int nodeB) {
        return find(nodeA) == find(nodeB);
    }

    public int componentSizeOf(int node) {
        return componentSize[find(node)];
    }

    public int componentCount() {
        return componentCount;
    }

    public int largestComponentSize() {
        return largestComponentSize;
    }

    /**
     * Evaluates whether at least one connected component holds a strict majority quorum
     * ({@code (totalNodes / 2) + 1}) and flags split-brain risk when partitions exist without a
     * strict majority island or when multiple non-trivial partitions coexist.
     */
    public ClusterHealth evaluateHealth() {
        int totalNodes = parent.length;
        int quorum = (totalNodes / 2) + 1;
        boolean hasMajority = largestComponentSize >= quorum;
        boolean splitBrainRisk = componentCount > 1 && !hasMajority;
        return new ClusterHealth(
                totalNodes,
                componentCount,
                largestComponentSize,
                quorum,
                hasMajority,
                splitBrainRisk
        );
    }

    private void validateNode(int node) {
        if (node < 0 || node >= parent.length) {
            throw new IllegalArgumentException(
                    "Node out of bounds [0, " + parent.length + "): " + node
            );
        }
    }
}