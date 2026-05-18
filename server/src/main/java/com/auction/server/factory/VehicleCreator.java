package com.auction.server.factory;

import com.auction.model.Item;
import com.auction.model.Vehicle;

/**
 * Concrete Creator cho Vehicle.
 */
public class VehicleCreator extends ItemCreator {

  private final Long id;
  private final String name;
  private final String description;
  private final double startingPrice;
  private final Long ownerId;

  public VehicleCreator(Long id, String name, String description,
                        double startingPrice, int mileage, String licensePlate, Long ownerId) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.startingPrice = startingPrice;
    this.ownerId = ownerId;
  }

  @Override
  public Item createItem() {
    return new Vehicle(id, name, description, startingPrice, ownerId);
  }
}
