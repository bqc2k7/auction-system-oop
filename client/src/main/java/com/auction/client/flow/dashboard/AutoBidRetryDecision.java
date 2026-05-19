package com.auction.client.flow.dashboard;

import com.auction.network.dto.SetAutoBidRequest;

public record AutoBidRetryDecision(
        boolean shouldSendRequest,
        boolean shouldReopenDialog,
        SetAutoBidRequest request,
        double submittedMaxAmount,
        String errorMessage
) {

    public static AutoBidRetryDecision invalid(String errorMessage) {
        return new AutoBidRetryDecision(false, true, null, 0, errorMessage);
    }

    public static AutoBidRetryDecision request(Long auctionId, double maxAmount) {
        return new AutoBidRetryDecision(
                true,
                false,
                new SetAutoBidRequest(auctionId, maxAmount),
                maxAmount,
                null
        );
    }
}
