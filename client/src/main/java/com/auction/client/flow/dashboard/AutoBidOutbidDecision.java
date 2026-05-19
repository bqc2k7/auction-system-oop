package com.auction.client.flow.dashboard;

public record AutoBidOutbidDecision(
        String maxAmountDisplay,
        double nextBid,
        boolean shouldSyncAutoBidUi,
        boolean shouldShowOutbidDialog
) {
}
