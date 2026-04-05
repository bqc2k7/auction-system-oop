package com.auction.model;

public class Art extends Item {

    public Art(Long id, String name, String description, double startingPrice) {
        super(id, name, description, startingPrice);
    }

    public Art(Art other) {
        super(other);
    }

    @Override
    public String getItemType() {
        return "ART";
    }
}