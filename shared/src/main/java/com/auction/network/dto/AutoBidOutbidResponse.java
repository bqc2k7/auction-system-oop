package com.auction.network.dto;

import java.io.Serializable;

public class AutoBidOutbidResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;
    private final double currentPrice;
    private final boolean isLeader;

    public AutoBidOutbidResponse(Long auctionId, double currentPrice, boolean isLeader) {
        this.auctionId = auctionId;
        this.currentPrice = currentPrice;
        this.isLeader = isLeader;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public boolean isLeader() {
        return isLeader;
    }
}
