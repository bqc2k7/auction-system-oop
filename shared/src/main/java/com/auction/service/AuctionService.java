package com.auction.service;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;

import java.time.LocalDateTime;
import java.util.Collection;

public interface AuctionService {
    void createAuction(Long id, Long itemId, LocalDateTime startTime,
                       LocalDateTime endTime);
    void placeBid(Long auctionId, Long userId, double bidPrice);

    void closeAuction(Long auctionId);

    Collection<Auction> getAllAuctions();

    void addObserver(AuctionObserver observer);

    void removeObserver(AuctionObserver observer);

    Auction getAuctionById(Long id); // READ (single item)

    void updateAuction (Long id, LocalDateTime start, LocalDateTime end);
}
