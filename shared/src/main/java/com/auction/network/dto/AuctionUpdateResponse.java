package com.auction.network.dto;

import java.io.Serializable;

public record AuctionUpdateResponse(Long auctionId, String eventType) implements Serializable {
    private static final long serialVersionUID = 1L;
}
