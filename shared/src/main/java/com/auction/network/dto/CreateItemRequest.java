package com.auction.network.dto;

import java.io.Serializable;

public class CreateItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String type;
    private final String name;
    private final String description;
    private final double startingPrice;

    public CreateItemRequest(String type, String name, String description, double startingPrice) {
        this.type = type;
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getStartingPrice() {
        return startingPrice;
    }
}
