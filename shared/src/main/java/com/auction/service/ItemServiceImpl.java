package com.auction.service;

import com.auction.factory.ArtCreator;
import com.auction.factory.ElectronicsCreator;
import com.auction.factory.ItemCreator;
import com.auction.factory.VehicleCreator;
import com.auction.model.Item;
import com.auction.repository.ItemRepository;
import com.auction.repository.ItemRepositoryImpl;
// import com.auction.util.AppConstant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ItemServiceImpl implements ItemService {

    // 1. Gọi Thủ kho ra làm việc
    private final ItemRepository repo = new ItemRepositoryImpl();

    // 2. Lưu trữ trên RAM (Dùng cấu trúc an toàn đa luồng)
    private final Map<Long, Item> items;

    public ItemServiceImpl() {
        // Load dữ liệu từ CSV lên RAM ngay khi khởi động
        this.items = new ConcurrentHashMap<>(repo.load());
    }

    @Override
    public synchronized Item addItem(String type, String name, String description, double startingPrice) {
        // --- BƯỚC 1: KIỂM TRA ĐẦU VÀO (VALIDATION) ---
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống!"); // Thích thì ông thay bằng AppConstant
        }
        if (startingPrice <= 0) {
            throw new IllegalArgumentException("Giá khởi điểm phải lớn hơn 0!");
        }
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Phải phân loại sản phẩm (Art, Electronics, Vehicle)!");
        }

        // --- BƯỚC 2: XIN ID MỚI TỪ THỦ KHO ---
        // Tự sinh ID dựa trên số ID tĩnh đang có trên RAM
        long newId = items.isEmpty() ? 1L : Collections.max(items.keySet()) + 1L;

        // --- BƯỚC 3: DÙNG FACTORY METHOD PATTERN ĐỂ TẠO OBJECT ---
        // Khởi tạo Concrete Creator tương ứng rồi mới gọi createItem()
        ItemCreator creator;
        switch (type.toUpperCase()) {
            case "ART":
                creator = new ArtCreator(newId, name, description, startingPrice, "", 0);
                break;
            case "ELECTRONICS":
                creator = new ElectronicsCreator(newId, name, description, startingPrice);
                break;
            case "VEHICLE":
                creator = new VehicleCreator(newId, name, description, startingPrice, 0, "");
                break;
            default:
                throw new IllegalArgumentException("Loại sản phẩm không hợp lệ: " + type);
        }
        Item newItem = creator.createItem();

        // --- BƯỚC 4: LƯU VÀO RAM VÀ GHI XUỐNG FILE CSV ---
        items.put(newId, newItem);
        repo.save(items.values());

        return newItem;
    }

    @Override
    public Optional<Item> getItemById(Long id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<Item> getAllItems() {
        // Trả về một bản copy để bảo vệ dữ liệu gốc trên RAM
        return new ArrayList<>(items.values());
    }

    @Override
    public void deleteItem(Long id){
        if (id == null) {
            throw new IllegalArgumentException("Id must not be null");
        }

        Item removed = items.remove(id);

        if (removed == null) {
            throw new IllegalArgumentException("Item not found");
        }
    }

    @Override
    public void updateItem(Long id, Item updatedItem) {
        if (id == null || updatedItem == null) {
            throw new IllegalArgumentException("Id and item must not be null");
        }

        if (!id.equals(updatedItem.getId())) {
            throw new IllegalArgumentException("Item ID mismatch");
        }

        Item old = items.replace(id, updatedItem);

        if (old == null) {
            throw new IllegalArgumentException("Item not found");
        }

        repo.save(items.values());
    }
}