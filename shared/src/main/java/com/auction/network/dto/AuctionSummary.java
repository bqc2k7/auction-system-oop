package com.auction.network.dto;

import com.auction.model.Auction;
import java.io.Serializable;
import java.util.Map;

public record AuctionSummary(
    Auction auction,
    Long highestBidderId,
    String highestBidderName,
    double currentAmount,
    Map<Long, String> bidderNamesById
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
