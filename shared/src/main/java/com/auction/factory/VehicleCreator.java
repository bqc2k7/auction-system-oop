package com.auction.factory;

import com.auction.model.Item;
import com.auction.model.Vehicle;

/**
 * Creator cụ thể cho loại Item: Vehicle.
 */
public class VehicleCreator implements ItemCreator {

    @Override
    public Item create(Long id, String name, String description, double startingPrice) {
        return new Vehicle(id, name, description, startingPrice);
    }

    @Override
    public String getSupportedType() {
        return "VEHICLE";
    }
}
