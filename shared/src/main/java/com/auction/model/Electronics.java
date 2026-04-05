package com.auction.model;

public class Electronics extends Item {

    public Electronics(Long id, String name, String description, double startingPrice) {
        super(id, name, description, startingPrice);
    }

    public Electronics(Electronics other) {
        super(other);
    }

    @Override
    public String getItemType() {
        return "ELECTRONICS";
    }
}