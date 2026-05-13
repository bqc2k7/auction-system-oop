package com.auction.network.dto;

import com.auction.model.Auction;
import java.io.Serializable;
import java.util.Collection;

public record GetAuctionsResponse(Collection<Auction> auctions) implements Serializable {
    private static final long serialVersionUID = 1L;
}
