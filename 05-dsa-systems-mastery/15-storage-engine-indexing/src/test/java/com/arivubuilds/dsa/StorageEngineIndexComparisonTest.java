package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageEngineIndexComparisonTest {

    @Test
    void lsmStoreResolvesLatestValuesDeletesAndRangeScans() {
        var lsm = new StorageEngineIndexComparison.LsmLeveledStore(3, 2, 4);
        lsm.put("k-10", "v1");
        lsm.put("k-20", "v2");
        lsm.put("k-30", "v3");
        lsm.put("k-20", "v2-updated");
        lsm.put("k-40", "v4");
        lsm.put("k-50", "v5");
        lsm.delete("k-10");
        lsm.flushMemTable();

        assertTrue(lsm.get("k-10").isEmpty());
        assertEquals("v2-updated", lsm.get("k-20").orElseThrow());

        var scanned = lsm.rangeScan("k-15", "k-45");
        assertEquals(3, scanned.size());
        assertEquals("k-20", scanned.get(0).key());
        assertEquals("k-30", scanned.get(1).key());
        assertEquals("k-40", scanned.get(2).key());

        var report = lsm.amplificationReport();
        assertTrue(report.writeAmplification() >= 1.0);
        assertEquals(2L, report.pointLookups());
    }

    @Test
    void pageOrderedIndexSupportsPointAndRangeQueriesWithSplitTracking() {
        var btree = new StorageEngineIndexComparison.PageOrderedIndex(2);
        btree.put("a", "1");
        btree.put("b", "2");
        btree.put("c", "3");

        assertEquals("2", btree.get("b").orElseThrow());
        assertEquals(2, btree.rangeScan("a", "c").size());
        assertTrue(btree.pageSplits() >= 1L);
    }
}
