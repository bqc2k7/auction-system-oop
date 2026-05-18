package com.auction.model;

public class Electronics extends Item {
  private static final long serialVersionUID = 1L;

  public Electronics(Long id, String name, String description, double startingPrice) {
    this(id, name, description, startingPrice, null);
  }

  public Electronics(Long id, String name, String description, double startingPrice, Long ownerId) {
    super(id, name, description, startingPrice, ownerId);
  }

  public Electronics(Electronics other) {
    super(other);
  }

  @Override
  public String getItemType() {
    return "ELECTRONICS";
  }
}