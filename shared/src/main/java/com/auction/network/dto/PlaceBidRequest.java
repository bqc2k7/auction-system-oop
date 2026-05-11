package com.auction.network.dto;

import java.io.Serializable;

public class PlaceBidRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;
    private final Long userId;
    private final double price;

    public PlaceBidRequest(Long auctionId, Long userId, double price) {
        this.auctionId = auctionId;
        this.userId = userId;
        this.price = price;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public Long getUserId() {
        return userId;
    }

    public double getPrice() {
        return price;
    }
}
