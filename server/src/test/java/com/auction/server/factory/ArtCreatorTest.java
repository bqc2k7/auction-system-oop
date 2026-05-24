package com.auction.server.factory;

import com.auction.model.Art;
import com.auction.model.Item;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ArtCreatorTest {

  @Test
  void testCreateArtItem() {
    ArtCreator creator = new ArtCreator(
        11L,
        "Mona Lisa",
        "Portrait",
        5000.0,
        "Da Vinci",
        1503,
        21L
    );

    Item item = creator.createItem();

    assertInstanceOf(Art.class, item);
    assertEquals(11L, item.getId());
    assertEquals("Mona Lisa", item.getName());
    assertEquals(5000.0, item.getStartingPrice(), 0.001);
    assertEquals(21L, item.getOwnerId());
  }
}
