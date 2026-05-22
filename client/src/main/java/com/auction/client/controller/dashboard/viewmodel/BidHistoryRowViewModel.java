package com.auction.client.controller.dashboard.viewmodel;

public record BidHistoryRowViewModel(
        String bidderName,
        String amount,
        String amountTooltip,
        boolean topBid
) {
}
