package com.auction.factory;

import com.auction.model.Item;

/**
 * Factory Method Pattern – chuẩn SOLID.
 *
 * Mỗi loại Item (Art, Electronics, Vehicle...) sẽ có một
 * class Creator cụ thể implement interface này.
 *
 * Nguyên tắc:
 * - Open/Closed: Thêm loại Item mới → tạo Creator mới, KHÔNG sửa ItemFactory.
 * - Single Responsibility: Mỗi Creator chỉ chịu trách nhiệm tạo 1 loại Item.
 */
public interface ItemCreator {

    /**
     * Tạo ra một Item cụ thể.
     *
     * @param id           ID của item
     * @param name         Tên item
     * @param description  Mô tả
     * @param startingPrice Giá khởi điểm
     * @return             Item tương ứng
     */
    Item create(Long id, String name, String description, double startingPrice);

    /**
     * Trả về loại item mà Creator này chịu trách nhiệm.
     * Dùng làm key đăng ký trong ItemFactory.
     * Ví dụ: "ART", "ELECTRONICS", "VEHICLE"
     *
     * @return type key (uppercase)
     */
    String getSupportedType();
}
