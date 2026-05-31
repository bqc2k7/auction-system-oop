package com.auction.network.dto;

import java.io.Serializable;

public class DeleteAuctionRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;

    public DeleteAuctionRequest(Long auctionId) {
        this.auctionId = auctionId;
    }

    public Long getAuctionId() {
        return auctionId;
    }
}
