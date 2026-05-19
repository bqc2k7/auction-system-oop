package com.auction.client.flow.dashboard;

public record AutoBidRetryServerResult(
        boolean shouldSyncAutoBidUi,
        boolean shouldReopenDialog,
        Double updatedLocalMaxAmount,
        String errorMessage
) {

    public static AutoBidRetryServerResult success(double updatedLocalMaxAmount) {
        return new AutoBidRetryServerResult(true, false, updatedLocalMaxAmount, null);
    }

    public static AutoBidRetryServerResult error(String errorMessage) {
        return new AutoBidRetryServerResult(false, true, null, errorMessage);
    }
}
