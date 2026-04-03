    package com.auction.model;
    //Immutable
    public final class Item {
        //Fields
        private final long id;
        private final String name;
        private final String description;
        private final double startingPrice;

        //Constructor
        public Item(long id, String name, String description, double startingPrice) {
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
            else {
                this.id = 0;
                this.name = "";
                this.description = "";
                this.startingPrice = 0.0;
            }
        }

        //Getter
        public long getId() {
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

    }
