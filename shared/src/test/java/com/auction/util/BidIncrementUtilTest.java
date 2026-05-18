package com.auction.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class BidIncrementUtilTest {

    @Test
    void testCalculateIncrement() {
        // 1 to 49,999 -> 5,000
        assertEquals(5000.0, BidIncrementUtil.calculateIncrement(100.0));
        assertEquals(5000.0, BidIncrementUtil.calculateIncrement(49999.0));

        // 50,000 to 999,999 -> 25,000
        assertEquals(25000.0, BidIncrementUtil.calculateIncrement(50000.0));
        assertEquals(25000.0, BidIncrementUtil.calculateIncrement(999999.0));

        // 1,000,000 to 4,999,999 -> 50,000
        assertEquals(50000.0, BidIncrementUtil.calculateIncrement(1000000.0));
        assertEquals(50000.0, BidIncrementUtil.calculateIncrement(4999999.0));

        // 5,000,000 to 9,999,999 -> 100,000
        assertEquals(100000.0, BidIncrementUtil.calculateIncrement(5000000.0));
        assertEquals(100000.0, BidIncrementUtil.calculateIncrement(9999999.0));

        // 10,000,000+ -> 250,000
        assertEquals(250000.0, BidIncrementUtil.calculateIncrement(10000000.0));
        assertEquals(250000.0, BidIncrementUtil.calculateIncrement(100000000.0));
    }
}
