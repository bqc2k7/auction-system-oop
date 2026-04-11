package com.auction.factory;

import com.auction.model.Item;

/**
 * Abstract Creator trong Factory Method Pattern.
 * Mỗi subclass sẽ override createItem() để khởi tạo loại Item cụ thể.
 */
public abstract class ItemCreator {

    /**
     * Factory Method – subclass bắt buộc phải implement.
     */
    public abstract Item createItem();
}
