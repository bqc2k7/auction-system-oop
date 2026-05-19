package com.auction.client.flow.dashboard;

import com.auction.network.dto.SetAutoBidRequest;

public record AutoBidToggleDecision(
        boolean shouldSendRequest,
        boolean shouldAskConfirmation,
        String errorMessage,
        SetAutoBidRequest request,
        double submittedMaxAmount,
        boolean toggleOff
) {

    public static AutoBidToggleDecision invalid(String errorMessage) {
        return new AutoBidToggleDecision(false, false, errorMessage, null, 0, false);
    }

    public static AutoBidToggleDecision requestToggleOn(Long auctionId, double maxAmount) {
        return new AutoBidToggleDecision(
                true,
                true,
                null,
                new SetAutoBidRequest(auctionId, maxAmount),
                maxAmount,
                false
        );
    }

    public static AutoBidToggleDecision requestToggleOff(Long auctionId) {
        return new AutoBidToggleDecision(
                true,
                true,
                null,
                new SetAutoBidRequest(auctionId, 0.0),
                0,
                true
        );
    }
}
