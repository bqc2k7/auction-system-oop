package com.auction.network.dto;

import com.auction.model.Auction;
import java.io.Serializable;

public record CreateAuctionResponse(Auction auction) implements Serializable {
    private static final long serialVersionUID = 1L;
}
