package com.auction.network.dto;

import java.io.Serializable;
import java.util.Collection;

public record GetAuctionsResponse(Collection<AuctionSummary> auctions) implements Serializable {
    private static final long serialVersionUID = 1L;
}
