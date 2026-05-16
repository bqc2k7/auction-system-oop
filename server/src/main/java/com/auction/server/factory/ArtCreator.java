package com.auction.server.factory;

import com.auction.model.Art;
import com.auction.model.Item;

/**
 * Concrete Creator cho Art.
 */
public class ArtCreator extends ItemCreator {

  private final Long id;
  private final String name;
  private final String description;
  private final double startingPrice;
  private final Long ownerId;


  public ArtCreator(Long id, String name, String description,
                    double startingPrice, String artist, int yearOfCreation, Long ownerId) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.startingPrice = startingPrice;
    this.ownerId = ownerId;
  }

  @Override
  public Item createItem() {
    return new Art(id, name, description, startingPrice, ownerId);
  }
}
