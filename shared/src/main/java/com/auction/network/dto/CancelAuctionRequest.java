package com.auction.network.dto;

import java.io.Serializable;

public class CancelAuctionRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;

    public CancelAuctionRequest(Long auctionId) {
        this.auctionId = auctionId;
    }

    public Long getAuctionId() {
        return auctionId;
    }
}
