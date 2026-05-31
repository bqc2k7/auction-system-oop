package com.auction.server.manager;

import com.auction.exception.ValidationException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuctionManagerTest {

  private AuctionManager manager;

  @BeforeEach
  void setUp() {
    manager = AuctionManager.getInstance();
    manager.reset();
  }

  @AfterEach
  void tearDown() {
    manager.reset();
  }

  @Test
  void testGetInstanceReturnsSingleton() {
    AuctionManager another = AuctionManager.getInstance();

    assertNotNull(another);
    assertTrue(manager == another);
  }

  @Test
  void testAddAuctionNullThrowsValidationException() {
    assertThrows(ValidationException.class, () -> manager.addAuction(null));
  }

  @Test
  void testAddAuctionWithNullIdThrowsValidationException() {
    Auction auction = new Auction(null, 10L, 100,
        LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    assertThrows(ValidationException.class, () -> manager.addAuction(auction));
  }

  @Test
  void testAddAuctionDuplicateIdThrowsValidationException() {
    Auction auction = createRunningAuction(1L, 10L);
    manager.addAuction(auction);

    Auction duplicate = createRunningAuction(1L, 11L);
    assertThrows(ValidationException.class, () -> manager.addAuction(duplicate));
  }

  @Test
  void testGetAuctionNullReturnsNull() {
    assertNull(manager.getAuction(null));
  }

  @Test
  void testGetAuctionReturnsInsertedAuction() {
    Auction auction = createRunningAuction(2L, 20L);
    manager.addAuction(auction);

    Auction found = manager.getAuction(2L);

    assertNotNull(found);
    assertEquals(2L, found.getId());
  }

  @Test
  void testGetAllAuctionsReturnsCopy() {
    manager.addAuction(createRunningAuction(3L, 30L));

    Collection<Auction> all = manager.getAllAuctions();
    all.clear();

    assertEquals(1, manager.getAllAuctions().size());
  }

  @Test
  void testRemoveAuctionNullDoesNothing() {
    manager.addAuction(createRunningAuction(4L, 40L));

    manager.removeAuction(null);

    assertEquals(1, manager.getAllAuctions().size());
  }

  @Test
  void testRemoveAuctionExistingRemovesAuction() {
    manager.addAuction(createRunningAuction(5L, 50L));

    manager.removeAuction(5L);

    assertNull(manager.getAuction(5L));
  }

  @Test
  void testPlaceBidNullAuctionIdThrowsValidationException() {
    Bid bid = new Bid(1L, 6L, 100L, 150, LocalDateTime.now());

    assertThrows(ValidationException.class, () -> manager.placeBid(null, bid));
  }

  @Test
  void testPlaceBidNullBidThrowsValidationException() {
    assertThrows(ValidationException.class, () -> manager.placeBid(6L, null));
  }

  @Test
  void testPlaceBidMismatchedAuctionIdThrowsValidationException() {
    manager.addAuction(createRunningAuction(6L, 60L));
    Bid bid = new Bid(1L, 7L, 100L, 150, LocalDateTime.now());

    assertThrows(ValidationException.class, () -> manager.placeBid(6L, bid));
  }

  @Test
  void testPlaceBidUnknownAuctionThrowsValidationException() {
    Bid bid = new Bid(1L, 999L, 100L, 150, LocalDateTime.now());

    assertThrows(ValidationException.class, () -> manager.placeBid(999L, bid));
  }

  @Test
  void testPlaceBidWithNullBidAuctionIdThrowsValidationException() {
    manager.addAuction(createRunningAuction(7L, 70L));
    Bid bid = new Bid(1L, null, 100L, 150, LocalDateTime.now());

    assertThrows(ValidationException.class, () -> manager.placeBid(7L, bid));
  }

  @Test
  void testPlaceBidSuccessAddsBidToAuction() {
    Auction auction = createRunningAuction(8L, 80L);
    manager.addAuction(auction);

    Bid bid = new Bid(1L, 8L, 100L, 150, LocalDateTime.now());
    manager.placeBid(8L, bid);

    assertEquals(1, manager.getAuction(8L).getBids().size());
  }

  @Test
  void testUpsertAuctionAddsThenReplacesAuction() {
    Auction first = createRunningAuction(9L, 90L);
    manager.upsertAuction(first);

    Auction replacement = createRunningAuction(9L, 91L);
    manager.upsertAuction(replacement);

    Auction found = manager.getAuction(9L);
    assertNotNull(found);
    assertEquals(91L, found.getItemId());
  }

  @Test
  void testResetClearsAllAuctions() {
    manager.addAuction(createRunningAuction(10L, 100L));
    manager.addAuction(createRunningAuction(11L, 110L));

    manager.reset();

    assertTrue(manager.getAllAuctions().isEmpty());
  }

  private Auction createRunningAuction(Long id, Long itemId) {
    return new Auction(id, itemId, 100,
        LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);
  }
}
