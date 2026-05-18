package com.auction.server.factory;

import com.auction.model.Item;
import com.auction.model.Vehicle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class VehicleCreatorTest {

  @Test
  void testCreateVehicleItem() {
    VehicleCreator creator = new VehicleCreator(
        10L,
        "Car",
        "Sedan",
        15000.0,
        12000,
        "30A-12345",
        20L
    );

    Item item = creator.createItem();

    assertInstanceOf(Vehicle.class, item);
    assertEquals(10L, item.getId());
    assertEquals("Car", item.getName());
    assertEquals(15000.0, item.getStartingPrice(), 0.001);
    assertEquals(20L, item.getOwnerId());
  }
}
