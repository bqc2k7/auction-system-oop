package com.auction.client.controller.dashboard.viewmodel;

import java.util.List;

public record BidderAuctionDetailViewModel(
        Long auctionId,
        String displayId,
        String productName,
        String currentPrice,
        String currentPriceTooltip,
        String currentPriceCaption,
        String minStep,
        String minStepTooltip,
        String status,
        String category,
        String startingPrice,
        String startingPriceTooltip,
        String description,
        List<ChartPoint> chartPoints,
        List<BidHistoryRowViewModel> bidHistoryRows,
        boolean autoBidEnabled,
        String autoBidMaxAmount
) {
    public record ChartPoint(int index, double amount, String tooltip) {
    }
}
