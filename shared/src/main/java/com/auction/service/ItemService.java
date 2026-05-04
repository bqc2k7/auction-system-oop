package com.auction.service;

import com.auction.model.Item;

import java.util.List;
import java.util.Optional;

public interface ItemService {
    // Gọi hàm này để đẻ ra 1 món hàng mới
    Item addItem(String type, String name, String description, double startingPrice);
    
    // Lấy thông tin 1 món hàng theo ID (trả về Optional để chống Null)
    Optional<Item> getItemById(Long id);
    
    // Lấy danh sách toàn bộ hàng hóa đang có
    List<Item> getAllItems();

    //Delete one item at a time
    void deleteItem(Long id);

    //Update one item at a time
    void updateItem(Long id, Item updatedItem);
}