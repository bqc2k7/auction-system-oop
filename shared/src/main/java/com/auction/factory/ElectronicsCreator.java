package com.auction.factory;

import com.auction.model.Electronics;
import com.auction.model.Item;

/**
 * Concrete Creator cho Electronics.
 */
public class ElectronicsCreator extends ItemCreator {

    private final Long id;
    private final String name;
    private final String description;
    private final double startingPrice;

    public ElectronicsCreator(Long id, String name, String description,
                              double startingPrice) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
    }

    @Override
    public Item createItem() {
        return new Electronics(id, name, description, startingPrice);
    }
}
