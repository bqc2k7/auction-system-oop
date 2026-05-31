package com.auction.client.controller.dashboard.viewmodel;

import com.auction.model.Auction;

public record AuctionRowViewModel(
        Long auctionId,
        String displayId,
        String productName,
        String currentPrice,
        String currentPriceTooltip,
        String leader,
        String minStep,
        String minStepTooltip,
        String time,
        String status,
        Auction auction
) {
}
