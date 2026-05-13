package com.auction.network.dto;

import java.io.Serializable;

public class BidUpdateResponse implements Serializable {
  private static final long serialVersionUID = 1L;

  private final Long auctionId;
  private final Long bidderId;
  private final double newPrice;

  public BidUpdateResponse(Long auctionId, Long bidderId, double newPrice) {
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.newPrice = newPrice;
  }

  public Long getAuctionId() {
    return auctionId;
  }

  public Long getBidderId() {
    return bidderId;
  }

  public double getNewPrice() {
    return newPrice;
  }
}
