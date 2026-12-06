package com.arivubuilds.dsa;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogCompactorTest {

    @Test
    void compactsDuplicatesAndFilteredEntriesInPlaceAndClearsTail() {
        long[] buffer = {101L, 101L, 0L, 102L, 102L, 102L, 105L, 0L, 109L, 999L};
        int activeLen = LogCompactor.compactInPlace(buffer, 9, id -> id > 0L, true);

        assertEquals(4, activeLen);
        assertArrayEquals(new long[]{101L, 102L, 105L, 109L}, Arrays.copyOf(buffer, activeLen));
        assertArrayEquals(new long[]{0L, 0L, 0L, 0L, 0L}, Arrays.copyOfRange(buffer, activeLen, 9));
        assertEquals(999L, buffer[9]);
    }

    @Test
    void handlesEmptyAndAllFilteredInputs() {
        long[] empty = new long[0];
        assertEquals(0, LogCompactor.compactActiveEvents(empty, 0));

        long[] allDropped = {0L, 0L, 0L};
        assertEquals(0, LogCompactor.compactActiveEvents(allDropped, 3));
        assertArrayEquals(new long[]{0L, 0L, 0L}, allDropped);
    }

    @Test
    void rejectsOutOfRangeLength() {
        assertThrows(IllegalArgumentException.class, () -> LogCompactor.compactActiveEvents(new long[3], 4));
        assertThrows(IllegalArgumentException.class, () -> LogCompactor.compactActiveEvents(new long[3], -1));
    }
}