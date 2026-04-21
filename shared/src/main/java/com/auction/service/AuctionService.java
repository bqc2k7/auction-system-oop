package com.auction.service;

import com.auction.model.Auction;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface AuctionService {
    void createAuction(Long id, Long itemId, LocalDateTime startTime, LocalDateTime endTime);

    void placeBid(Long auctionId, Long userId, double bidPrice);

    void closeAuction(Long auctionId);

    void updateAuction(Auction auction);

    Optional<Auction> getAuctionById(Long auctionId);

    Collection<Auction> getAllAuctions();

    void addObserver(AuctionObserver observer);

    void removeObserver(AuctionObserver observer);
}
