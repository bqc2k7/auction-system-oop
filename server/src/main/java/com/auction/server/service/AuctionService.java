package com.auction.server.service;

import com.auction.model.Auction;

import java.time.LocalDateTime;
import java.util.Collection;

public interface AuctionService {
  Auction createAuction(Long itemId, LocalDateTime startTime,
                        LocalDateTime endTime,
                        double minStep,
                        Long creatorUserId,
                        String creatorRole);

  void placeBid(Long auctionId, Long userId, double bidPrice);

  void triggerAutoBids(Long auctionId);

  void closeAuction(Long auctionId);

  Collection<Auction> getAllAuctions();

  void addObserver(AuctionObserver observer);

  void removeObserver(AuctionObserver observer);

  void notifyAuctionUpdated(Long auctionId, String eventType);

  Auction getAuctionById(Long id); // READ (single item)

  void updateAuction(Long id, LocalDateTime start, LocalDateTime end);

  void updateAuction(Long id, LocalDateTime start, LocalDateTime end, double minStep,
                     Long userId, String role);

  void deleteAuction(Long id, Long userId, String role);

  void cancelAuction(Long id, Long userId, String role);

  void cancelAuctionsBySeller(Long sellerId);
  void removeBidsByBidder(Long bidderId);

  void payAuction(Long auctionId, Long bidderId);
}
