package com.auction.model;

import com.auction.exception.ValidationException;
import java.io.Serializable;
import java.util.Objects;

public abstract class Item implements Serializable {

  private static final long serialVersionUID = 1L;

  private final Long id;
  private final String name;
  private final String description;
  private final double startingPrice;
  private final Long ownerId;

  public Item(Long id, String name, String description, double startingPrice, Long ownerId) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.startingPrice = startingPrice;
    this.ownerId = ownerId;
  }

  public Item(Item other) {
    if (other == null) {
      throw new ValidationException("Item null");
    }
    this.id = other.id;
    this.name = other.name;
    this.description = other.description;
    this.startingPrice = other.startingPrice;
    this.ownerId = other.ownerId;
  }

  // ===== ABSTRACT =====
  public abstract String getItemType();

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public double getStartingPrice() {
    return startingPrice;
  }

  public Long getOwnerId() {
    return ownerId;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Item)) {
      return false;
    }
    Item item = (Item) o;
    return Objects.equals(id, item.id);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id);
  }
}