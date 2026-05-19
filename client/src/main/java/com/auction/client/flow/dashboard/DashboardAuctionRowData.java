package com.auction.client.flow.dashboard;

import com.auction.model.Auction;

public record DashboardAuctionRowData(
        String id,
        String name,
        String currentPrice,
        String leader,
        String minStep,
        String time,
        String status,
        Auction auction
) {
}
