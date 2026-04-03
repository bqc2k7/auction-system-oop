package com.auction.model;
import com.auction.exception.InvalidBidException;

import java.util.*;
import java.time.LocalDateTime;

public class Auction {
    //Fields
    private List<Bid> bidList;
    private Long id;
    private Item item;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private boolean status;

    //Constructor
    public Auction(){
        this.bidList = new ArrayList<>();
    }
    public Auction(Long id, Item item, LocalDateTime startTime, LocalDateTime endTime, boolean status){
        this.id = id;
        this.item = item;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.bidList = new ArrayList<>();
    }

    //Copy Constructor
    public Auction(Auction other){
        if (other != null) {
            this.id = other.id;
            this.item = other.getItem();
            this.startTime = other.startTime;
            this.endTime = other.endTime;
            this.status = other.status;
            this.bidList = new ArrayList<>();
            if (other.bidList != null) {
                for (int i = 0; i < other.bidList.size(); i++){
                    this.bidList.add(new Bid(other.bidList.get(i)));
                }
            }
        }
    }

    //Getter
    public Long getId(){
        return id;
    }
    public Item getItem(){
        return item;
    }
    public LocalDateTime getStartTime(){
        return startTime;
    }
    public LocalDateTime getEndTime(){
        return endTime;
    }
    public boolean getStatus(){
        return status;
    }

    public List<Bid> getBidList() {
        List<Bid> newBidList = new ArrayList<>();
        if (bidList != null){
            for (Bid bid : this.bidList){
                newBidList.add(new Bid(bid));
            }
        }
        return newBidList;
    }

    //Setter
    public void setId(Long id){
        this.id = id;
    }
    public void setItem(Item item){
        this.item = item;
    }
    public void setStartTime(LocalDateTime startTime){
        this.startTime = startTime;
    }
    public void setEndTime(LocalDateTime endTime){
        this.endTime = endTime;
    }
    public void setStatus(boolean status) {
        this.status = status;
    }

    //Methods
    public void addBid(Bid bid){
        if (bid == null) {
            throw new InvalidBidException("Bid cannot be null!");
        }
        Bid copyBid = new Bid(bid);
        this.bidList.add(copyBid);
    }
}
