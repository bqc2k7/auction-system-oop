package com.auction.model;

public class Admin extends User {

    public Admin(String username, String password, String email, String address) {
        super(username, password, email, address);
    }

    public Admin(Long id, String username, String password, String email, String address) {
        super(id, username, password, email, address);
    }

    public Admin(Admin other) {
        super(other);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}