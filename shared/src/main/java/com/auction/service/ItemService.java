package com.auction.service;

import com.auction.model.Item;
import com.auction.repository.ItemRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class ItemService {

    private final ItemRepository itemRepo;
    private final Map<Long, Item> itemsCache;
    private final AtomicLong currentMaxId;

    public ItemService() {
        this.itemRepo = new ItemRepository();
        this.itemsCache = new ConcurrentHashMap<>(itemRepo.loadFromFile());

        long maxId = 0L;
        for (Long id : itemsCache.keySet()) {
            if (id > maxId) {
                maxId = id;
            }
        }
        this.currentMaxId = new AtomicLong(maxId);
    }

    public synchronized Item addItem(String name, String description, double startingPrice) {
        validateItem(name, startingPrice);

        long newId = currentMaxId.incrementAndGet();
        Item newItem = new Item(newId, name, description, startingPrice);

        itemsCache.put(newId, newItem);
        itemRepo.saveToFile(itemsCache.values());

        return newItem;
    }

    public Map<Long, Item> getAllItems() {
        return new ConcurrentHashMap<>(itemsCache);
    }

    public Item getItemById(long id) {
        Item foundItem = itemsCache.get(id);
        if (foundItem == null) {
            throw new RuntimeException("Không tìm thấy sản phẩm với ID: " + id);
        }

        return foundItem;
    }

    public void validateItem(String name, double startingPrice) {
        if (name == null || name.trim().isEmpty()) {
            throw new RuntimeException("❌ Tên sản phẩm không được để trống");
        }

        if (startingPrice <= 0) {
            throw new RuntimeException("❌ Giá khởi điểm phải lớn hơn 0");
        }
    }
}
