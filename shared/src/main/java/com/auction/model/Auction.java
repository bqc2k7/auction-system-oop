package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class Auction implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long itemId; // FIX DESIGN
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private AuctionStatus status;

    private final List<Bid> bids = new ArrayList<>();

    // 🔹 New fields
    private Bid highestBid;     // current leader (can change)
    private Long winnerId;    // final result (only set when closed)

    public Auction() {}

    public Auction(Long id, Long itemId, LocalDateTime startTime,
                   LocalDateTime endTime, AuctionStatus status) {
        this.id = id;
        this.itemId = itemId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public Auction(Auction other) {
        if (other == null) throw new IllegalArgumentException("Auction null");
        synchronized (other) {
            this.id = other.id;
            this.itemId = other.itemId;
            this.startTime = other.startTime;
            this.endTime = other.endTime;
            this.status = other.status;

            for (Bid b : other.bids) {
                this.bids.add(new Bid(b));
            }
        }
    }

    public synchronized void addBid(Bid bid) {
        if (bid == null) throw new IllegalArgumentException("Bid cannot be null");

        LocalDateTime now = LocalDateTime.now();

        if (status == AuctionStatus.OPEN &&
                now.isAfter(startTime)) {
            status = AuctionStatus.RUNNING;
        }

        if (status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Auction is not running");
        }

        if (now.isAfter(endTime)) {
            throw new AuctionClosedException("Auction expired");
        }

        double currentMax = (highestBid == null) ? 0.0 : highestBid.getAmount();

        if (bid.getAmount() <= currentMax) {
            throw new InvalidBidException("Giá đặt phải lớn hơn giá cao nhất hiện tại (" + currentMax + ")");
        }

        Bid newBid = new Bid(bid); //defensive copy
        bids.add(newBid);
        highestBid = newBid;
    }

    public synchronized List<Bid> getBids() {
        return new ArrayList<>(bids);
    }

    public Long getId() { return id; }
    public Long getItemId() { return itemId; }
    public AuctionStatus getStatus() { return status; }
    public LocalDateTime getStartTime() { return startTime;}
    public LocalDateTime getEndTime() {return endTime;}

    public void setStatus(AuctionStatus status) {
        this.status = status;
    }
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }
    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Auction)) return false;
        Auction auction = (Auction) o;
        return Objects.equals(id, auction.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    //close cho Auction
    public synchronized void close() {
        if (status == AuctionStatus.PAID) {
            throw new AuctionClosedException("AUCTION HAS BEEN PAID");
        }

        if (status == AuctionStatus.CANCELED) {
            throw new AuctionClosedException("AUCTION HAS BEEN CANCELED");
        }

        //Safe for hydration
        if (highestBid == null && !bids.isEmpty()) {
            highestBid = bids.stream()
                    .max(Comparator.comparingDouble(Bid::getAmount))
                    .orElse(null);
        }

        // No bids → cancel auction
        if (highestBid == null) {
            status = AuctionStatus.CANCELED;
            winnerId = null;
            return;
        }

        // Has bids → finalize winner
        winnerId = highestBid.getBidderId();
        status = AuctionStatus.FINISHED;
    }

    //paid marking
    public synchronized void markAsPaid(Long BidderId) {
        if (winnerId == null) {
            throw new IllegalStateException("No winner for this auction");
        }

        if (!winnerId.equals(BidderId)) {
            throw new IllegalArgumentException("Only the winner can pay");
        }

        status = AuctionStatus.PAID;
    }
}
