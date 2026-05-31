package com.auction.server.repository;

import com.auction.model.Item;

import java.util.Collection;
import java.util.Map;

public interface ItemRepository {
  Map<Long, Item> load();

  void save(Collection<Item> items);
}
