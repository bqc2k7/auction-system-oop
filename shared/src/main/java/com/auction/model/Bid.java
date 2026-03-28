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
    public Bid(Bid other){
        this.id = other.id;
        this.auction = other.auction;
        this.bidder = other.bidder;
        this.bidAmount = other.bidAmount;
        this.bidTime = other.bidTime;
    }

    // Constructor đầy đủ tham số
    public Bid(String id, Auction auction, User bidder, double bidAmount, LocalDateTime bidTime) {
        this.id = id;
        this.auction = auction;
        this.bidder = bidder;
        this.bidAmount = bidAmount;
        this.bidTime = bidTime;
    }

    //Getter, Setter
    public String getId() {return id;}

    public void setId(String id) {
        this.id = id;
    }

    public Auction getAuction() {
        return new Auction(this.auction);
    }

    public void setAuction(Auction auction) {
        this.auction = auction;
    }

    public User getBidder() {
        return new User(this.bidder);
    }

    public void setBidder(User bidder) {
        this.bidder = bidder;
    }

    public double getBidAmount() {
        return bidAmount;
    }

    public void setBidAmount(double bidAmount) {
        this.bidAmount = bidAmount;
    }

    public LocalDateTime getBidTime() {
        return bidTime;
    }

    public void setBidTime(LocalDateTime bidTime) {
        this.bidTime = bidTime;
    }
}

