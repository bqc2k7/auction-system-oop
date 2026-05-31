package com.auction.network.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoBidDtoTest {

  @Test
  void setAutoBidRequestExposesConstructorValues() {
    SetAutoBidRequest request = new SetAutoBidRequest(10L, 500.0);

    assertEquals(10L, request.getAuctionId());
    assertEquals(500.0, request.getMaxAmount(), 0.001);
  }

  @Test
  void outbidResponseExposesFullConstructorValues() {
    AutoBidOutbidResponse response = new AutoBidOutbidResponse(10L, 250.0, 300.0, 500.0, false);

    assertEquals(10L, response.getAuctionId());
    assertEquals(250.0, response.getCurrentPrice(), 0.001);
    assertEquals(300.0, response.getNextBidAmount(), 0.001);
    assertEquals(500.0, response.getMaxAmount(), 0.001);
    assertFalse(response.isLeader());
  }

  @Test
  void outbidResponseKeepsBackwardCompatibleConstructors() {
    AutoBidOutbidResponse basic = new AutoBidOutbidResponse(11L, 260.0, true);
    AutoBidOutbidResponse withNextBid = new AutoBidOutbidResponse(12L, 270.0, 320.0, false);

    assertEquals(0.0, basic.getNextBidAmount(), 0.001);
    assertEquals(0.0, basic.getMaxAmount(), 0.001);
    assertTrue(basic.isLeader());
    assertEquals(320.0, withNextBid.getNextBidAmount(), 0.001);
    assertEquals(0.0, withNextBid.getMaxAmount(), 0.001);
    assertFalse(withNextBid.isLeader());
  }
}
