package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Auction implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long itemId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private volatile AuctionStatus status;
    private Long winnerId;

    private final List<Bid> bids = new ArrayList<>();

    public Auction() {}

    public Auction(Long id, Long itemId, LocalDateTime startTime,
                   LocalDateTime endTime, AuctionStatus status) {
        this(id, itemId, startTime, endTime, status, null);
    }

    public Auction(Long id, Long itemId, LocalDateTime startTime,
                   LocalDateTime endTime, AuctionStatus status, Long winnerId) {
        this.id = id;
        this.itemId = itemId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.winnerId = winnerId;
    }

    public Auction(Auction other) {
        if (other == null) {
            throw new IllegalArgumentException("Auction null");
        }
        synchronized (other) {
            this.id = other.id;
            this.itemId = other.itemId;
            this.startTime = other.startTime;
            this.endTime = other.endTime;
            this.status = other.status;
            this.winnerId = other.winnerId;

            for (Bid bid : other.bids) {
                this.bids.add(new Bid(bid));
            }
        }
    }

    public synchronized void addBid(Bid bid) {
        if (bid == null) {
            throw new IllegalArgumentException("Bid cannot be null");
        }
        if (status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Auction is not running");
        }

        validateBidAmount(bid);
        bids.add(new Bid(bid));
    }

    public synchronized void addBidDirect(Bid bid) {
        if (bid == null) {
            throw new IllegalArgumentException("Bid cannot be null");
        }
        bids.add(new Bid(bid));
    }

    private void validateBidAmount(Bid bid) {
        double currentMax = bids.stream()
                .mapToDouble(Bid::getAmount)
                .max()
                .orElse(0.0);

        if (bid.getAmount() <= currentMax) {
            throw new InvalidBidException("Giá đặt phải lớn hơn giá cao nhất hiện tại (" + currentMax + ")");
        }
    }

    public synchronized List<Bid> getBids() {
        return new ArrayList<>(bids);
    }

    public Long getId() { return id; }
    public Long getItemId() { return itemId; }
    public AuctionStatus getStatus() { return status; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public synchronized Long getWinnerId() { return winnerId; }

    public synchronized void setStatus(AuctionStatus status) {
        this.status = status;
    }

    public synchronized void setWinnerId(Long winnerId) {
        this.winnerId = winnerId;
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
}
