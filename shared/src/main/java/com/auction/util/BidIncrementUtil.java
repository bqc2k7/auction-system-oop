package com.auction.util;

public class BidIncrementUtil {
    public static double calculateIncrement(double currentPrice) {
        if (currentPrice < 10) {
            return 0.5;
        } else if (currentPrice < 50) {
            return 1.0;
        } else if (currentPrice < 100) {
            return 5.0;
        } else if (currentPrice < 200) {
            return 10;
        } else if (currentPrice < 500) {
            return 20;
        } else if (currentPrice < 1000){
            return 30;
        } else if (currentPrice < 2500) {
            return 50;
        } else if (currentPrice < 5000) {
            return 75;
        } else {
            return 100;
        }
    }
}
