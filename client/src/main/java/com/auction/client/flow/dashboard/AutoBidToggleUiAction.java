package com.auction.client.flow.dashboard;

public record AutoBidToggleUiAction(
        boolean shouldPutLocalMax,
        boolean shouldRemoveLocalMax,
        Double updatedLocalMaxAmount,
        boolean shouldSyncUi,
        boolean shouldShowError,
        String errorMessage
) {
    static AutoBidToggleUiAction putAndSync(double maxAmount) {
        return new AutoBidToggleUiAction(true, false, maxAmount, true, false, null);
    }

    static AutoBidToggleUiAction removeAndSync() {
        return new AutoBidToggleUiAction(false, true, null, true, false, null);
    }

    static AutoBidToggleUiAction error(String message) {
        return new AutoBidToggleUiAction(false, false, null, false, true, message);
    }
}
