package com.auction.service;

public interface AuctionService {
    boolean placeBid(Long auctionId, Long userId, double bidPrice);

    void addObserver(AuctionObserver observer);

    void removeObserver(AuctionObserver observer);
}
