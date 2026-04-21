package com.auction.service;

import com.auction.factory.ArtCreator;
import com.auction.factory.ElectronicsCreator;
import com.auction.factory.ItemCreator;
import com.auction.factory.VehicleCreator;
import com.auction.model.Art;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.Vehicle;
import com.auction.repository.ItemRepository;
import com.auction.repository.ItemRepositoryImpl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ItemServiceImpl implements ItemService {

    private final ItemRepository repo = new ItemRepositoryImpl();
    private final Map<Long, Item> items;

    public ItemServiceImpl() {
        this.items = new ConcurrentHashMap<>(repo.load());
    }

    @Override
    public synchronized Item addItem(String type, String name, String description, double startingPrice) {
        validateItemInput(type, name, startingPrice);

        long newId = items.isEmpty() ? 1L : Collections.max(items.keySet()) + 1L;
        ItemCreator creator = createCreator(type, newId, name, description, startingPrice);
        Item newItem = creator.createItem();

        items.put(newId, newItem);
        repo.save(items.values());
        return copyItem(newItem);
    }

    @Override
    public synchronized void updateItem(Item item) {
        if (item == null || item.getId() == null) {
            throw new IllegalArgumentException("Item is required");
        }
        if (!items.containsKey(item.getId())) {
            throw new IllegalArgumentException("Item not found: " + item.getId());
        }

        items.put(item.getId(), copyItem(item));
        repo.save(items.values());
    }

    @Override
    public synchronized void deleteItem(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Item id is required");
        }
        if (items.remove(id) == null) {
            throw new IllegalArgumentException("Item not found: " + id);
        }
        repo.save(items.values());
    }

    @Override
    public Optional<Item> getItemById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Item item = items.get(id);
        return item == null ? Optional.empty() : Optional.of(copyItem(item));
    }

    @Override
    public List<Item> getAllItems() {
        List<Item> result = new ArrayList<>();
        for (Item item : items.values()) {
            result.add(copyItem(item));
        }
        return result;
    }

    private void validateItemInput(String type, String name, double startingPrice) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống");
        }
        if (startingPrice <= 0) {
            throw new IllegalArgumentException("Giá khởi điểm phải lớn hơn 0");
        }
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Phải phân loại sản phẩm");
        }
    }

    private ItemCreator createCreator(String type, long id, String name, String description, double startingPrice) {
        switch (type.toUpperCase()) {
            case "ART":
                return new ArtCreator(id, name, description, startingPrice);
            case "ELECTRONICS":
                return new ElectronicsCreator(id, name, description, startingPrice);
            case "VEHICLE":
                return new VehicleCreator(id, name, description, startingPrice);
            default:
                throw new IllegalArgumentException("Loại sản phẩm không hợp lệ: " + type);
        }
    }

    private Item copyItem(Item item) {
        if (item instanceof Art) {
            return new Art((Art) item);
        }
        if (item instanceof Electronics) {
            return new Electronics((Electronics) item);
        }
        if (item instanceof Vehicle) {
            return new Vehicle((Vehicle) item);
        }
        throw new IllegalArgumentException("Unsupported item type: " + item.getClass().getName());
    }
}
