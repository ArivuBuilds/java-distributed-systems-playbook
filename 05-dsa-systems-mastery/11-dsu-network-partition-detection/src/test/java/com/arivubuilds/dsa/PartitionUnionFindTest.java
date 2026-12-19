package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartitionUnionFindTest {

    @Test
    void detectsQuorumVsSplitBrainAcrossPartitions() {
        // 5-node cluster -> majority quorum is 3
        PartitionUnionFind cluster = new PartitionUnionFind(5);
        cluster.union(0, 1);
        cluster.union(1, 2); // island A has 3 nodes (quorum met)
        cluster.union(3, 4); // island B has 2 nodes

        assertEquals(2, cluster.componentCount());
        assertTrue(cluster.areConnected(0, 2));
        assertFalse(cluster.areConnected(0, 3));

        var majorityHealthy = cluster.evaluateHealth();
        assertEquals(3, majorityHealthy.majorityQuorumRequired());
        assertTrue(majorityHealthy.hasMajorityComponent());
        assertFalse(majorityHealthy.splitBrainRisk());

        // 4-node cluster split 2 vs 2 -> quorum is 3, neither side has majority -> splitBrainRisk
        var evenSplit = PartitionUnionFind.fromActiveLinks(
                4,
                List.of(new PartitionUnionFind.Link(0, 1), new PartitionUnionFind.Link(2, 3))
        ).evaluateHealth();

        assertEquals(2, evenSplit.componentCount());
        assertEquals(2, evenSplit.largestComponentSize());
        assertEquals(3, evenSplit.majorityQuorumRequired());
        assertFalse(evenSplit.hasMajorityComponent());
        assertTrue(evenSplit.splitBrainRisk());
    }

    @Test
    void rejectsOutOfRangeNodeIndices() {
        PartitionUnionFind dsu = new PartitionUnionFind(3);
        assertThrows(IllegalArgumentException.class, () -> dsu.find(-1));
        assertThrows(IllegalArgumentException.class, () -> dsu.union(0, 3));
    }
}