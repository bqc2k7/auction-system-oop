package com.auction.util;

public class BidIncrementUtil {

    private static final double THRESHOLD_1 = 50000.0;
    private static final double THRESHOLD_2 = 1000000.0;
    private static final double THRESHOLD_3 = 5000000.0;
    private static final double THRESHOLD_4 = 10000000.0;

    private static final double INCREMENT_1 = 5000.0;
    private static final double INCREMENT_2 = 25000.0;
    private static final double INCREMENT_3 = 50000.0;
    private static final double INCREMENT_4 = 100000.0;
    private static final double INCREMENT_MAX = 250000.0;

    public static double calculateIncrement(double currentPrice) {
        if (currentPrice < THRESHOLD_1) {
            return INCREMENT_1;
        } else if (currentPrice < THRESHOLD_2) {
            return INCREMENT_2;
        } else if (currentPrice < THRESHOLD_3) {
            return INCREMENT_3;
        } else if (currentPrice < THRESHOLD_4) {
            return INCREMENT_4;
        } else {
            return INCREMENT_MAX;
        }
    }
}
