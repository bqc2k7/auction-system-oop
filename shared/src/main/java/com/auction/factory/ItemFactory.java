package com.auction.factory;

import com.auction.model.*;

public class ItemFactory {

    public static Item createItem(String type, Long id, String name,
                                  String desc, double price) {

        switch (type.toUpperCase()) {
            case "ART":
                return new Art(id, name, desc, price);
            case "ELECTRONICS":
                return new Electronics(id, name, desc, price);
            case "VEHICLE":
                return new Vehicle(id, name, desc, price);
            default:
                throw new IllegalArgumentException("Invalid type");
        }
    }
}