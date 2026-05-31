package com.auction.network.dto;

import java.io.Serializable;

public class SetAutoBidRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;
    private final double maxAmount;

    public SetAutoBidRequest(Long auctionId, double maxAmount) {
        this.auctionId = auctionId;
        this.maxAmount = maxAmount;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public double getMaxAmount() {
        return maxAmount;
    }
}
