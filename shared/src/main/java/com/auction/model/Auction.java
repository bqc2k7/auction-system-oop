package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import com.auction.exception.ValidationException;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class Auction implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long itemId;
    private double startingPrice;
    private double minStep;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private AuctionStatus status;

    private final List<Bid> bids = new ArrayList<>();

    private Bid highestBid;
    private Long winnerId;    // final result (only set when closed)

    public Auction() {
    }

    public Auction(Long id, Long itemId, LocalDateTime startTime,
                   LocalDateTime endTime, AuctionStatus status) {
        this(id, itemId, 0.0, 0.0, startTime, endTime, status);
    }

    public Auction(Long id, Long itemId, double startingPrice, LocalDateTime startTime,
                   LocalDateTime endTime, AuctionStatus status) {
        this(id, itemId, startingPrice, 0.0, startTime, endTime, status);
    }

    public Auction(Long id, Long itemId, double startingPrice, double minStep, LocalDateTime startTime,
                   LocalDateTime endTime, AuctionStatus status) {
        this.id = id;
        this.itemId = itemId;
        this.startingPrice = startingPrice;
        this.minStep = minStep;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public Auction(Auction other) {
        if (other == null) {
            throw new ValidationException("Auction null");
        }
        synchronized (other) {
            this.highestBid =
                    (other.highestBid == null)
                            ? null
                            : new Bid(other.highestBid);
            this.winnerId = other.winnerId;
            this.id = other.id;
            this.itemId = other.itemId;
            this.startingPrice = other.startingPrice;
            this.minStep = other.minStep;
            this.startTime = other.startTime;
            this.endTime = other.endTime;
            this.status = other.status;

            for (Bid b : other.bids) {
                this.bids.add(new Bid(b));
            }
        }
    }

    public synchronized void addBid(Bid bid) {
        refreshStatus();

        if (bid == null) {
            throw new ValidationException("Bid cannot be null");
        }

        if (status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Auction is not running");
        }

        // Prevent self-outbid
        if (highestBid != null
            && highestBid.getBidderId().equals(bid.getBidderId())) {
            throw new InvalidBidException(
                "Leading bidder cannot place another bid");
        }

        if (highestBid == null) {
            if (bid.getAmount() < startingPrice) {
                throw new InvalidBidException("Giá đặt tối thiểu là " + startingPrice);
            }
        } else {
            double currentMax = highestBid.getAmount();
            double minimumBid = currentMax + minStep;
            if (bid.getAmount() <= currentMax || bid.getAmount() < minimumBid) {
                throw new InvalidBidException("Giá đặt tối thiểu là " + minimumBid);
            }
        }

        Bid newBid = new Bid(bid); //defensive copy
        bids.add(newBid);
        highestBid = newBid;
    }

    public synchronized List<Bid> getBids() {
        return new ArrayList<>(bids);
    }

    public synchronized boolean removeBidsByBidder(Long bidderId) {
        if (bidderId == null) {
            return false;
        }

        boolean removed = bids.removeIf(b -> bidderId.equals(b.getBidderId()));
        if (removed) {
            // Recalculate highestBid
            highestBid = bids.stream()
                    .max(Comparator.comparingDouble(Bid::getAmount))
                    .orElse(null);
        }
        return removed;
    }

    public Long getId() {
        return id;
    }

    public Long getItemId() {
        return itemId;
    }

    public double getStartingPrice() {
        return startingPrice;
    }

    public double getMinStep() {
        return minStep;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public Bid getHighestBid() {
        return highestBid == null
                ? null
                : new Bid(highestBid);
    }

    public Long getWinnerId() {
        return winnerId;
    }

    public synchronized void setStatus(AuctionStatus status) {
        this.status = status;
    }

    public synchronized void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public synchronized void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public synchronized void setMinStep(double minStep) {
        this.minStep = minStep;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Auction)) {
            return false;
        }
        Auction auction = (Auction) o;
        return Objects.equals(id, auction.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    //close cho Auction
    public synchronized void close() {
        if (status == AuctionStatus.CANCELED
                || status == AuctionStatus.FINISHED
                || status == AuctionStatus.PAID) {
            return;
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
    public synchronized void markAsPaid(Long bidderId) {
        refreshStatus();

        if (winnerId == null) {
            throw new IllegalStateException("No winner for this auction");
        }

        if (!winnerId.equals(bidderId)) {
            throw new ValidationException("Only the winner can pay");
        }

        status = AuctionStatus.PAID;
    }

    public synchronized void refreshStatus() {

        LocalDateTime now = LocalDateTime.now();

        // Final states never change
        if (status == AuctionStatus.FINISHED
                || status == AuctionStatus.CANCELED
                || status == AuctionStatus.PAID) {
            return;
        }

        // Auction expired
        if (!now.isBefore(endTime)) {
            close();
            return;
        }

        // Auction currently active
        if (!now.isBefore(startTime)) {
            status = AuctionStatus.RUNNING;
        } else {
            status = AuctionStatus.OPEN;
        }
    }
}
