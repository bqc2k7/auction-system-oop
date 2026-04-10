package com.auction.factory;

import com.auction.model.Art;
import com.auction.model.Item;

/**
 * Creator cụ thể cho loại Item: Art.
 * Muốn thêm loại mới → tạo class mới như thế này, KHÔNG sửa ItemFactory.
 */
public class ArtCreator implements ItemCreator {

    @Override
    public Item create(Long id, String name, String description, double startingPrice) {
        return new Art(id, name, description, startingPrice);
    }

    @Override
    public String getSupportedType() {
        return "ART";
    }
}
