package com.auction.server.factory;

import com.auction.model.Electronics;
import com.auction.model.Item;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ElectronicsCreatorTest {

  @Test
  void testCreateElectronicsItem() {
    ElectronicsCreator creator = new ElectronicsCreator(
        12L,
        "Laptop",
        "Ultrabook",
        2500.0,
        22L
    );

    Item item = creator.createItem();

    assertInstanceOf(Electronics.class, item);
    assertEquals(12L, item.getId());
    assertEquals("Laptop", item.getName());
    assertEquals(2500.0, item.getStartingPrice(), 0.001);
    assertEquals(22L, item.getOwnerId());
  }
}
