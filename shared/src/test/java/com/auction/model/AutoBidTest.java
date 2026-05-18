package com.auction.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AutoBidTest {

  @Test
  void constructorStoresAutoBidValues() {
    AutoBid autoBid = new AutoBid(10L, 20L, 300.0);

    assertEquals(10L, autoBid.getUserId());
    assertEquals(20L, autoBid.getAuctionId());
    assertEquals(300.0, autoBid.getMaxAmount(), 0.001);
  }

  @Test
  void settersUpdateAutoBidValues() {
    AutoBid autoBid = new AutoBid(10L, 20L, 300.0);

    autoBid.setUserId(11L);
    autoBid.setAuctionId(21L);
    autoBid.setMaxAmount(350.0);

    assertEquals(11L, autoBid.getUserId());
    assertEquals(21L, autoBid.getAuctionId());
    assertEquals(350.0, autoBid.getMaxAmount(), 0.001);
  }
}
