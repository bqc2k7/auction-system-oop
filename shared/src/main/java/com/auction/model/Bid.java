package com.auction.model;

import com.auction.exception.ValidationException;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

public class Bid implements Serializable {

  private static final long serialVersionUID = 1L;

  private Long id;
  private Long auctionId;
  private Long bidderId;
  private double amount;
  private LocalDateTime time;

  public Bid() {
  }

  public Bid(Long id, Long auctionId, Long bidderId, double amount, LocalDateTime time) {
    this.id = id;
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.amount = amount;
    this.time = time;
  }

  public Bid(Bid other) {
    if (other == null) {
      throw new ValidationException("Bid null");
    }
    this.id = other.id;
    this.auctionId = other.auctionId;
    this.bidderId = other.bidderId;
    this.amount = other.amount;
    this.time = other.time;
  }

  public Long getId() {
    return id;
  }

  public Long getAuctionId() {
    return auctionId;
  }

  public Long getBidderId() {
    return bidderId;
  }

  public double getAmount() {
    return amount;
  }

  public LocalDateTime getTime() {
    return time;
  }

  public void setId(Long id) {
    this.id = id;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Bid)) {
      return false;
    }
    Bid bid = (Bid) o;
    return Objects.equals(id, bid.id);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id);
  }
}