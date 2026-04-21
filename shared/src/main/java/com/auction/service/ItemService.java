package com.auction.service;

import com.auction.model.Item;

import java.util.List;
import java.util.Optional;

public interface ItemService {
    Item addItem(String type, String name, String description, double startingPrice);

    void updateItem(Item item);

    void deleteItem(Long id);

    Optional<Item> getItemById(Long id);

    List<Item> getAllItems();
}
