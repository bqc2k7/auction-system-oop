package com.auction.network.dto;

import com.auction.model.Auction;
import java.io.Serializable;

public record AuctionSummary(
    Auction auction,
    Long highestBidderId,
    String highestBidderName,
    double currentAmount
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
