package com.auction.model;
import java.util.*;
import java.time.LocalDateTime;

public class Auction {
    //Fields
    private Long id;
    private Item item;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private boolean status;

    //Constructor
    public Auction(){}
    public Auction(Long id, Item item, LocalDateTime startTime, LocalDateTime endTime, boolean status){
        this.id = id;
        this.item = new Item(item);
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    //Copy Constructor
    public Auction(Auction other){
        if (other != null) {
            this.id = other.id;
            this.item = other.getItem();
            this.startTime = other.startTime;
            this.endTime = other.endTime;
            this.status = other.status;
        }
    }

    //Getter
    public Long getId(){
        return id;
    }
    public Item getItem(){
        if (this.item == null) {return null;}
        else {return new Item(this.item);}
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
}
