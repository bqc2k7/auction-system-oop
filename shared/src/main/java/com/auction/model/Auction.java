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
    private Long itemId; // FIX DESIGN
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private volatile AuctionStatus status;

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
        if (bid == null) throw new IllegalArgumentException("Bid cannot be null");

        if (this.status == AuctionStatus.FINISHED) {
            throw new AuctionClosedException("Phiên đấu giá đã kết thúc! Không thể đặt giá.");
        }

        double currentMax = bids.stream()
                .mapToDouble(Bid::getAmount)
                .max()
                .orElse(0.0);

        if (bid.getAmount() <= currentMax) {
            throw new InvalidBidException("Giá đặt phải lớn hơn giá cao nhất hiện tại (" + currentMax + ")");
        }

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

    public synchronized void setStatus(AuctionStatus status) {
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
