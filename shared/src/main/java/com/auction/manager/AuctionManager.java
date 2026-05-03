package com.auction.manager;

import com.auction.model.Auction;
import com.auction.model.Bid;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AuctionManager {

    private static volatile AuctionManager instance;

    private final Map<Long, Auction> activeAuctions;

    private AuctionManager() {
        this.activeAuctions = new ConcurrentHashMap<>();
    }

    public static AuctionManager getInstance() {
        if (instance == null) {
            synchronized (AuctionManager.class) {
                if (instance == null) {
                    instance = new AuctionManager();
                }
            }
        }
        return instance;
    }

    // =========================
    // AUCTION MANAGEMENT
    // =========================

    public void addAuction(Auction auction) {
        if (auction == null || auction.getId() == null) {
            throw new IllegalArgumentException("Invalid auction");
        }

        Auction existing = activeAuctions.putIfAbsent(auction.getId(), auction);
        if (existing != null) {
            throw new IllegalArgumentException("Auction already exists");
        }
    }

    public Auction getAuction(Long id) {
        if (id == null) return null;
        return activeAuctions.get(id); // RETURN REAL OBJECT
    }

    public Collection<Auction> getAllAuctions() {
        return new ArrayList<>(activeAuctions.values());
    }

    public void removeAuction(Long id) {
        if (id != null) {
            activeAuctions.remove(id);
        }
    }

    // =========================
    // BIDDING (THREAD-SAFE)
    // =========================

    public void placeBid(Long auctionId, Bid bid) {
        if (auctionId == null || bid == null || bid.getAuctionId() == null || !auctionId.equals(bid.getAuctionId())) {
            throw new IllegalArgumentException("Dữ liệu Bid không hợp lệ");
        }

        Auction auction = activeAuctions.get(auctionId);

        if (auction == null) {
            throw new IllegalArgumentException("Auction not found");
        }

        auction.addBid(bid); //NO synchronized because AuctionService already does that
    }

    // =========================
    // UPSERTAUCTION
    // =========================
    public void upsertAuction(Auction auction) {
        activeAuctions.put(auction.getId(), auction);
    }

    public void reset() {
        activeAuctions.clear();
    }
}
