package com.auction.factory;

import com.auction.model.Electronics;
import com.auction.model.Item;

/**
 * Creator cụ thể cho loại Item: Electronics.
 */
public class ElectronicsCreator implements ItemCreator {

    @Override
    public Item create(Long id, String name, String description, double startingPrice) {
        return new Electronics(id, name, description, startingPrice);
    }

    @Override
    public String getSupportedType() {
        return "ELECTRONICS";
    }
}
