package com.auction.model;

public class Seller extends User {
    private static final long serialVersionUID = 1L;

    public Seller(String username, String password, String email, String address) {
        super(username, password, email, address);
    }

    public Seller(Long id, String username, String password, String email, String address) {
        super(id, username, password, email, address);
    }

    public Seller(Seller other) {
        super(other);
    }

    @Override
    public String getRole() {
        return "SELLER";
    }
}