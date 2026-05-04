package com.auction.model;

public class Vehicle extends Item {
    private static final long serialVersionUID = 1L;

    public Vehicle(Long id, String name, String description, double startingPrice) {
        super(id, name, description, startingPrice);
    }

    public Vehicle(Vehicle other) {
        super(other);
    }

    @Override
    public String getItemType() {
        return "VEHICLE";
    }
}