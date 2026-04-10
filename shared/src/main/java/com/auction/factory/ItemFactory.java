package com.auction.factory;

import com.auction.model.Item;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry-based Factory – chuẩn SOLID (Open/Closed Principle).
 *
 * Cách hoạt động:
 *  1. Mỗi loại Item có một {@link ItemCreator} tương ứng.
 *  2. Creator tự đăng ký vào ItemFactory qua {@link #register(ItemCreator)}.
 *  3. {@link #createItem} tra cứu registry và gọi đúng creator.
 *
 * Thêm loại Item mới (ví dụ: Jewelry):
 *  → Tạo JewelryCreator implements ItemCreator   ← chỉ làm vậy thôi
 *  → Gọi ItemFactory.register(new JewelryCreator())
 *  → KHÔNG cần sửa bất kỳ dòng nào trong ItemFactory  ← OCP đạt!
 */
public class ItemFactory {

    // Registry: type-key → creator
    private static final Map<String, ItemCreator> registry = new HashMap<>();

    // Đăng ký sẵn các creator mặc định khi class được load
    static {
        register(new ArtCreator());
        register(new ElectronicsCreator());
        register(new VehicleCreator());
    }

    // Ngăn khởi tạo – đây là utility class thuần static
    private ItemFactory() {}

    /**
     * Đăng ký một creator vào registry.
     * Gọi một lần lúc khởi động hoặc trong static block của Creator.
     *
     * @param creator Creator cần đăng ký (không được null)
     */
    public static void register(ItemCreator creator) {
        if (creator == null) throw new IllegalArgumentException("Creator không được null");
        registry.put(creator.getSupportedType().toUpperCase(), creator);
    }

    /**
     * Tạo Item theo loại.
     *
     * @param type         Loại item: "ART", "ELECTRONICS", "VEHICLE", ...
     * @param id           ID
     * @param name         Tên
     * @param description  Mô tả
     * @param startingPrice Giá khởi điểm
     * @return             Item tương ứng
     * @throws IllegalArgumentException nếu type không được hỗ trợ
     */
    public static Item createItem(String type, Long id, String name,
                                  String description, double startingPrice) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Type không được để trống");
        }

        ItemCreator creator = registry.get(type.toUpperCase());

        if (creator == null) {
            throw new IllegalArgumentException(
                "Loại item không được hỗ trợ: '" + type + "'. "
                + "Các loại hợp lệ: " + registry.keySet()
            );
        }

        return creator.create(id, name, description, startingPrice);
    }
}