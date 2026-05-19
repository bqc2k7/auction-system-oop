package com.auction.client.flow.dashboard;

public record OutbidDialogServerResult(
        boolean shouldSyncAutoBidUi,
        boolean shouldReopenDialog,
        Double updatedLocalMaxAmount,
        String errorMessage
) {

    public static OutbidDialogServerResult success(double submittedMaxAmount) {
        return new OutbidDialogServerResult(true, false, submittedMaxAmount, null);
    }

    public static OutbidDialogServerResult error(String errorMessage) {
        return new OutbidDialogServerResult(false, true, null, errorMessage);
    }
}
