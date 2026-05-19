package com.auction.server.manager;

import com.auction.exception.ValidationException;
import com.auction.model.AutoBid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoBidManagerTest {

  private static final long AUCTION_ID = 9001L;
  private static final long USER_ID = 101L;
  private static final long OTHER_USER_ID = 102L;

  private final AutoBidManager manager = AutoBidManager.getInstance();

  @AfterEach
  void tearDown() {
    manager.removeAutoBid(AUCTION_ID, USER_ID);
    manager.removeAutoBid(AUCTION_ID, OTHER_USER_ID);
  }

  @Test
  void addAutoBidStoresBidForAuction() {
    AutoBid autoBid = new AutoBid(USER_ID, AUCTION_ID, 500.0);

    manager.addAutoBids(autoBid);

    Collection<AutoBid> autoBids = manager.getAutoBidsForAuction(AUCTION_ID);
    assertEquals(1, autoBids.size());
    assertEquals(500.0, autoBids.iterator().next().getMaxAmount(), 0.001);
  }

  @Test
  void addAutoBidReplacesSameUserForSameAuction() {
    manager.addAutoBids(new AutoBid(USER_ID, AUCTION_ID, 500.0));

    manager.addAutoBids(new AutoBid(USER_ID, AUCTION_ID, 700.0));

    Collection<AutoBid> autoBids = manager.getAutoBidsForAuction(AUCTION_ID);
    assertEquals(1, autoBids.size());
    assertEquals(700.0, autoBids.iterator().next().getMaxAmount(), 0.001);
  }

  @Test
  void addAutoBidRejectsInvalidInput() {
    assertThrows(ValidationException.class, () -> manager.addAutoBids(null));
    assertThrows(ValidationException.class, () -> manager.addAutoBids(new AutoBid(null, AUCTION_ID, 500.0)));
    assertThrows(ValidationException.class, () -> manager.addAutoBids(new AutoBid(USER_ID, null, 500.0)));
  }

  @Test
  void removeAutoBidOnlyRemovesSelectedUser() {
    manager.addAutoBids(new AutoBid(USER_ID, AUCTION_ID, 500.0));
    manager.addAutoBids(new AutoBid(OTHER_USER_ID, AUCTION_ID, 600.0));

    manager.removeAutoBid(AUCTION_ID, USER_ID);

    Collection<AutoBid> autoBids = manager.getAutoBidsForAuction(AUCTION_ID);
    assertEquals(1, autoBids.size());
    assertEquals(OTHER_USER_ID, autoBids.iterator().next().getUserId());
  }

  @Test
  void getAutoBidsForUnknownAuctionReturnsEmptyCollection() {
    assertTrue(manager.getAutoBidsForAuction(-1L).isEmpty());
  }
}
