package com.auction.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
        if (bid == null) return;
        bids.add(new Bid(bid));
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
