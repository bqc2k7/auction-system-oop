package com.auction.client.flow.dashboard;

public record BidValidationResult(boolean ok, double amount, String errorMessage) {

    public static BidValidationResult success(double amount) {
        return new BidValidationResult(true, amount, null);
    }

    public static BidValidationResult failure(String errorMessage) {
        return new BidValidationResult(false, 0, errorMessage);
    }
}
