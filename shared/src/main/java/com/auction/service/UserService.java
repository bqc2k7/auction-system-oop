package com.auction.service;

import com.auction.model.User;

public interface UserService {
    void register(User user);
    User login(String username, String password);
}