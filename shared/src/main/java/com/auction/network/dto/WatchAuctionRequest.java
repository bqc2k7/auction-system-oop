package com.auction.network.dto;

import java.io.Serializable;

public class WatchAuctionRequest implements Serializable {
  private static final long serialVersionUID = 1L;

  private final Long auctionId;

  public WatchAuctionRequest(Long auctionId) {
    this.auctionId = auctionId;
  }

  public Long getAuctionId() {
    return auctionId;
  }
}
