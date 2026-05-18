package com.auction.server.service;

import com.auction.exception.ValidationException;
import com.auction.server.factory.ArtCreator;
import com.auction.server.factory.ElectronicsCreator;
import com.auction.server.factory.ItemCreator;
import com.auction.server.factory.VehicleCreator;
import com.auction.model.Item;
import com.auction.server.manager.AuctionManager;
import com.auction.server.repository.ItemRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import com.auction.server.validator.ItemValidator;

public class ItemServiceImpl implements ItemService {

  // 1. Gọi Thủ kho ra làm việc
  private final ItemRepository repo;

  // 2. Lưu trữ trên RAM (Dùng cấu trúc an toàn đa luồng)
  private final Map<Long, Item> items;

  public ItemServiceImpl(ItemRepository repo) {
    this.repo = repo;

    // Load dữ liệu từ file .dat lên RAM ngay khi khởi động
    Map<Long, Item> loadedItems = new ConcurrentHashMap<>(repo.load());

    int removedCount = (int) loadedItems.values().stream()
        .filter(item -> item == null || item.getOwnerId() == null)
        .count();

    if (removedCount > 0) {
      loadedItems.entrySet().removeIf(entry -> entry.getValue() == null
          || entry.getValue().getOwnerId() == null);
      System.out.println("[Warning] Removed " + removedCount + " legacy items without ownerId");
      repo.save(loadedItems.values());
    }

    this.items = loadedItems;
  }

  @Override
  public synchronized Item addItem(String type, String name, String description,
                                   double startingPrice, Long ownerId) {
    // --- BƯỚC 1: KIỂM TRA ĐẦU VÀO (VALIDATION) ---
    ItemValidator.validateAddItem(type, name, description, startingPrice);
    if (ownerId == null) {
      throw new ValidationException("Owner id cannot be null");
    }

    // --- BƯỚC 2: XIN ID MỚI TỪ THỦ KHO ---
    // Tự sinh ID dựa trên số ID tĩnh đang có trên RAM
    long newId = items.isEmpty() ? 1L : Collections.max(items.keySet()) + 1L;

    // --- BƯỚC 3: DÙNG FACTORY METHOD PATTERN ĐỂ TẠO OBJECT ---
    // Khởi tạo Concrete Creator tương ứng rồi mới gọi createItem()
    ItemCreator creator;
    switch (type.toUpperCase()) {
      case "ART":
        creator = new ArtCreator(newId, name, description, startingPrice, "", 0, ownerId);
        break;
      case "ELECTRONICS":
        creator = new ElectronicsCreator(newId, name, description, startingPrice, ownerId);
        break;
      case "VEHICLE":
        creator = new VehicleCreator(newId, name, description, startingPrice, 0, "", ownerId);
        break;
      default:
        throw new ValidationException("Loại sản phẩm không hợp lệ: " + type);
    }
    Item newItem = creator.createItem();

    // --- BƯỚC 4: LƯU VÀO RAM VÀ GHI XUỐNG FILE .dat ---
    items.put(newId, newItem);
    repo.save(items.values());

    return newItem;
  }

  @Override
  public Optional<Item> getItemById(Long id) {
    if (id == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(items.get(id));
  }

  @Override
  public synchronized List<Item> getAllItems() {
    // Trả về một bản copy để bảo vệ dữ liệu gốc trên RAM
    return new ArrayList<>(items.values());
  }

  @Override
  public synchronized List<Item> getItemsByOwnerId(Long ownerId) {
    if (ownerId == null) {
      return List.of();
    }

    return items.values().stream()
        .filter(item -> ownerId.equals(item.getOwnerId()))
        .toList();
  }

  @Override
  public synchronized void deleteItem(Long id) {
    ItemValidator.validateDelete(id);

    if (AuctionManager.getInstance().getAllAuctions().stream()
        .anyMatch(auction -> id.equals(auction.getItemId()))) {
      throw new ValidationException("Cannot delete item with existing auction");
    }

    Item removed = items.remove(id);

    if (removed == null) {
      throw new ValidationException("Item not found");
    }

    repo.save(items.values());
  }

  @Override
  public synchronized void deleteItemForOwner(Long id, Long ownerId) {
    Item item = items.get(id);
    if (item == null) {
      throw new ValidationException("Item not found");
    }
    if (ownerId == null || !ownerId.equals(item.getOwnerId())) {
      throw new ValidationException("Unauthorized: item does not belong to seller");
    }
    deleteItem(id);
  }

  @Override
  public synchronized void updateItem(Long id, Item updatedItem) {
    ItemValidator.validateUpdate(id, updatedItem);

    if (AuctionManager.getInstance().getAllAuctions().stream()
        .anyMatch(auction -> id.equals(auction.getItemId()))) {
      throw new ValidationException("Cannot update item with existing auction");
    }

    Item old = items.replace(id, updatedItem);

    if (old == null) {
      throw new ValidationException("Item not found");
    }

    repo.save(items.values());
  }

  @Override
  public synchronized void updateItemForOwner(Long id, Item updatedItem, Long ownerId) {
    Item old = items.get(id);
    if (old == null) {
      throw new ValidationException("Item not found");
    }
    if (ownerId == null || !ownerId.equals(old.getOwnerId())) {
      throw new ValidationException("Unauthorized: item does not belong to seller");
    }
    if (!ownerId.equals(updatedItem.getOwnerId())) {
      throw new ValidationException("Item owner cannot be changed");
    }
    updateItem(id, updatedItem);
  }
}
