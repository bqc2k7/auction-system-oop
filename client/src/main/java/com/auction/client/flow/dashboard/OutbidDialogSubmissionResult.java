package com.auction.client.flow.dashboard;

import com.auction.network.dto.SetAutoBidRequest;

public record OutbidDialogSubmissionResult(
        boolean shouldSendRequest,
        boolean shouldReopenDialog,
        SetAutoBidRequest request,
        double submittedMaxAmount,
        String errorMessage
) {

    public static OutbidDialogSubmissionResult invalid(String errorMessage) {
        return new OutbidDialogSubmissionResult(false, true, null, 0, errorMessage);
    }

    public static OutbidDialogSubmissionResult request(Long auctionId, double maxAmount) {
        return new OutbidDialogSubmissionResult(
                true,
                false,
                new SetAutoBidRequest(auctionId, maxAmount),
                maxAmount,
                null
        );
    }
}
