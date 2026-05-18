package com.auction.network.dto;

import java.io.Serializable;

public class AutoBidOutbidResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;
    private final double currentPrice;
    private final double nextBidAmount; // Giá tối thiểu cần để dẫn đầu tiếp theo
    private final double maxAmount;    // Mức giá tối đa cũ của người dùng
    private final boolean isLeader;

    public AutoBidOutbidResponse(Long auctionId, double currentPrice, boolean isLeader) {
        this(auctionId, currentPrice, 0.0, 0.0, isLeader);
    }

    public AutoBidOutbidResponse(Long auctionId, double currentPrice, double nextBidAmount, boolean isLeader) {
        this(auctionId, currentPrice, nextBidAmount, 0.0, isLeader);
    }

    public AutoBidOutbidResponse(Long auctionId, double currentPrice, double nextBidAmount,
                                 double maxAmount, boolean isLeader) {
        this.auctionId = auctionId;
        this.currentPrice = currentPrice;
        this.nextBidAmount = nextBidAmount;
        this.maxAmount = maxAmount;
        this.isLeader = isLeader;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public double getNextBidAmount() {
        return nextBidAmount;
    }

    public double getMaxAmount() {
        return maxAmount;
    }

    public boolean isLeader() {
        return isLeader;
    }
}
