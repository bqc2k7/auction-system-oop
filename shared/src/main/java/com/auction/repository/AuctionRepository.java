package com.auction.repository;

import com.auction.model.Auction;

import java.util.Collection;
import java.util.Map;

public interface AuctionRepository {
    Map<Long, Auction> load();

    void save(Collection<Auction> auctions);

    Auction findById(Long id);
}
