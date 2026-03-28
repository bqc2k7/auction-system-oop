package com.auction.model;

public class Item {
    //Attributes
    private int id;
    private String name;
    private String description;
    private double startingPrice;

    //Constructor
    public Item(int id, String name, String description, double startingPrice) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
    }

    //Copy constructor
    public Item(Item other) {
        if (other != null) {
        this.id = other.id;
        this.name = other.name;
        this.description = other.description;
        this.startingPrice = other.startingPrice;
        }
    }

    //Getter
    public int getId() {
        return id;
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

    //Setter
    public void setId(int id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStartingPrice(double startingPrice) {
        this.startingPrice = startingPrice;
    }
}
