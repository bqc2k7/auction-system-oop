package com.auction.util;

public class BidIncrementUtil {

    private static final double THRESHOLD_1 = 10000.0;
    private static final double THRESHOLD_2 = 50000.0;
    private static final double THRESHOLD_3 = 100000.0;
    private static final double THRESHOLD_4 = 200000.0;
    private static final double THRESHOLD_5 = 500000.0;
    private static final double THRESHOLD_6 = 1000000.0;
    private static final double THRESHOLD_7 = 2500000.0;
    private static final double THRESHOLD_8 = 5000000.0;

    private static final double INCREMENT_1 = 2000.0;
    private static final double INCREMENT_2 = 5000.0;
    private static final double INCREMENT_3 = 10000.0;
    private static final double INCREMENT_4 = 25000.0;
    private static final double INCREMENT_5 = 50000.0;
    private static final double INCREMENT_6 = 80000.0;
    private static final double INCREMENT_7 = 100000.0;
    private static final double INCREMENT_8 = 150000.0;
    private static final double INCREMENT_MAX = 200000.0;

    public static double calculateIncrement(double currentPrice) {
        if (currentPrice < THRESHOLD_1) {
            return INCREMENT_1;
        } else if (currentPrice < THRESHOLD_2) {
            return INCREMENT_2;
        } else if (currentPrice < THRESHOLD_3) {
            return INCREMENT_3;
        } else if (currentPrice < THRESHOLD_4) {
            return INCREMENT_4;
        } else if (currentPrice < THRESHOLD_5) {
            return INCREMENT_5;
        } else if (currentPrice < THRESHOLD_6) {
            return INCREMENT_6;
        } else if (currentPrice < THRESHOLD_7) {
            return INCREMENT_7;
        } else if (currentPrice < THRESHOLD_8) {
            return INCREMENT_8;
        } else {
            return INCREMENT_MAX;
        }
    }
}
