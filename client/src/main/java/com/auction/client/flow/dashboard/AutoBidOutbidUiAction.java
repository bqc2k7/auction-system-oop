package com.auction.client.flow.dashboard;

public record AutoBidOutbidUiAction(
        boolean shouldRemoveLocalMax,
        boolean shouldPutLocalMax,
        Double updatedLocalMaxAmount,
        boolean shouldSyncUi,
        boolean shouldOpenDialog,
        double nextBid,
        String maxAmountDisplay,
        boolean shouldReopenDialog,
        boolean shouldShowError,
        String errorMessage
) {
    static AutoBidOutbidUiAction removeOnly() {
        return new AutoBidOutbidUiAction(true, false, null, false, false, 0, null, false, false, null);
    }

    static AutoBidOutbidUiAction removeSyncAndOpen(double nextBid, String maxAmountDisplay) {
        return new AutoBidOutbidUiAction(true, false, null, true, true, nextBid, maxAmountDisplay, false, false, null);
    }

    static AutoBidOutbidUiAction retrySuccess(double maxAmount) {
        return new AutoBidOutbidUiAction(false, true, maxAmount, true, false, 0, null, false, false, null);
    }

    static AutoBidOutbidUiAction retryError(String message) {
        return new AutoBidOutbidUiAction(false, false, null, false, false, 0, null, true, true, message);
    }
}
