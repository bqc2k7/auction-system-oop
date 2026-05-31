package com.auction.server.service;

import com.auction.model.Item;

import java.util.List;
import java.util.Optional;

public interface ItemService {
  // Gọi hàm này để đẻ ra 1 món hàng mới
  Item addItem(String type, String name, String description, double startingPrice, Long ownerId);

  // Lấy thông tin 1 món hàng theo ID (trả về Optional để chống Null)
  Optional<Item> getItemById(Long id);

  // Lấy danh sách toàn bộ hàng hóa đang có
  List<Item> getAllItems();

  List<Item> getItemsByOwnerId(Long ownerId);

  //Delete one item at a time
  void deleteItem(Long id);

  //Update one item at a time
  void updateItem(Long id, Item updatedItem);

  void updateItemForOwner(Long id, Item updatedItem, Long ownerId);

  void deleteItemForOwner(Long id, Long ownerId);
}
