package com.auction.model;

public class Vehicle extends Item {
  private static final long serialVersionUID = 1L;

  public Vehicle(Long id, String name, String description, double startingPrice) {
    this(id, name, description, startingPrice, null);
  }

  public Vehicle(Long id, String name, String description, double startingPrice, Long ownerId) {
    super(id, name, description, startingPrice, ownerId);
  }

  public Vehicle(Vehicle other) {
    super(other);
  }

  @Override
  public String getItemType() {
    return "VEHICLE";
  }
}