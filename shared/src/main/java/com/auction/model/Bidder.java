package com.auction.model;

public class Bidder extends User {
    private static final long serialVersionUID = 1L;

    public Bidder(String username, String password, String email, String address) {
        super(username, password, email, address);
    }

    public Bidder(Long id, String username, String password, String email, String address) {
        super(id, username, password, email, address);
    }

    public Bidder(Bidder other) {
        super(other);
    }

    @Override
    public String getRole() {
        return "BIDDER";
    }
}