package com.auction.network.dto;

import java.io.Serializable;

public class UpdateItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long itemId;
    private final String type;
    private final String name;
    private final String description;
    private final double startingPrice;

    public UpdateItemRequest(Long itemId, String type, String name, String description, double startingPrice) {
        this.itemId = itemId;
        this.type = type;
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
    }

    public Long getItemId() {
        return itemId;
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
