package com.auction.service;

public interface AuctionService {
    void placeBid(Long auctionId, Long userId, double bidPrice);

    void addObserver(AuctionObserver observer);

    void removeObserver(AuctionObserver observer);
}
