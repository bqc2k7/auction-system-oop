package com.auction.network.dto;

import java.io.Serializable;

public class PlaceBidRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;
    private final double price;

    public PlaceBidRequest(Long auctionId, double price) {
        this.auctionId = auctionId;
        this.price = price;
    }

    public Long getAuctionId() {
        return auctionId;
    }



    public double getPrice() {
        return price;
    }
}
