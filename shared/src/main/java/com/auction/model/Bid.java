package com.auction.model;

import java.time.LocalDateTime;

public class Bid {
    private String id;
    private Auction auction;
    private User bidder;
    private double bidAmount;
    private LocalDateTime bidTime;

    // Constructor không tham số
    public Bid() {}

    // Copy Constructor
    public Bid(Bid other) {
        if (other != null) {
            this.id = other.id;
            this.auction = new Auction(other.auction);
            this.bidder = new User(other.bidder);
            this.bidAmount = other.bidAmount;
            this.bidTime = other.bidTime;
        }
    }

    // Constructor đủ tham số
    public Bid(String id, Auction auction, User bidder, double bidAmount, LocalDateTime bidTime) {
        this.id = id;
        this.auction = auction;
        this.bidder = bidder;
        this.bidAmount = bidAmount;
        this.bidTime = bidTime;
    }

    //Getter
    public String getId() {return id;}

    public Auction getAuction() {
        if (this.auction!=null) {
            return new Auction(this.auction);
        }
        return null;
    }

    public User getBidder() {
        if (this.bidder!=null) {
            return new User(this.bidder);
        }
        return null;
    }

    public double getBidAmount() {
        return bidAmount;
    }

    public LocalDateTime getBidTime() {
        return bidTime;
    }

    //Setter

    public void setId(String id) {
        this.id = id;
    }

    public void setAuction(Auction auction) {
        this.auction = auction;
    }

    public void setBidder(User bidder) {
        this.bidder = bidder;
    }

    public void setBidAmount(double bidAmount) {
        this.bidAmount = bidAmount;
    }

    public void setBidTime(LocalDateTime bidTime) {
        this.bidTime = bidTime;
    }
}

