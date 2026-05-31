package com.auction.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BidIncrementUtilTest {

    @Test
    void shouldReturnExpectedIncrementForAllPriceBands() {
        assertEquals(2000.0, BidIncrementUtil.calculateIncrement(0));
        assertEquals(2000.0, BidIncrementUtil.calculateIncrement(9999.99));

        assertEquals(5000.0, BidIncrementUtil.calculateIncrement(10000.0));
        assertEquals(5000.0, BidIncrementUtil.calculateIncrement(49999.99));

        assertEquals(10000.0, BidIncrementUtil.calculateIncrement(50000.0));
        assertEquals(10000.0, BidIncrementUtil.calculateIncrement(99999.99));

        assertEquals(25000.0, BidIncrementUtil.calculateIncrement(100000.0));
        assertEquals(25000.0, BidIncrementUtil.calculateIncrement(199999.99));

        assertEquals(50000.0, BidIncrementUtil.calculateIncrement(200000.0));
        assertEquals(50000.0, BidIncrementUtil.calculateIncrement(499999.99));

        assertEquals(80000.0, BidIncrementUtil.calculateIncrement(500000.0));
        assertEquals(80000.0, BidIncrementUtil.calculateIncrement(999999.99));

        assertEquals(100000.0, BidIncrementUtil.calculateIncrement(1000000.0));
        assertEquals(100000.0, BidIncrementUtil.calculateIncrement(2499999.99));

        assertEquals(150000.0, BidIncrementUtil.calculateIncrement(2500000.0));
        assertEquals(150000.0, BidIncrementUtil.calculateIncrement(4999999.99));

        assertEquals(200000.0, BidIncrementUtil.calculateIncrement(5000000.0));
        assertEquals(200000.0, BidIncrementUtil.calculateIncrement(7000000.0));
    }

    @Test
    void shouldReturnSmallScaleIncrementForTestingBands() {
        assertEquals(0.5, BidIncrementUtil.calculateIncrement(5.0));
        assertEquals(1.0, BidIncrementUtil.calculateIncrement(10.0));
        assertEquals(5.0, BidIncrementUtil.calculateIncrement(50.0));
        assertEquals(10.0, BidIncrementUtil.calculateIncrement(100.0));
        assertEquals(20.0, BidIncrementUtil.calculateIncrement(200.0));
        assertEquals(30.0, BidIncrementUtil.calculateIncrement(500.0));
        assertEquals(30.0, BidIncrementUtil.calculateIncrement(999.0));
    }
}
