package com.auction.model;

import java.io.Serializable;

public class AutoBid implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long auctionId;
    private double maxAmount;

    public AutoBid(Long userId, Long auctionId, double maxAmount) {
        this.userId = userId;
        this.auctionId = auctionId;
        this.maxAmount = maxAmount;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(long auctionId) {
        this.auctionId = auctionId;
    }

    public double getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(double maxAmount) {
        this.maxAmount = maxAmount;
    }
}
