package com.auction.service;

import com.auction.model.User;

import java.util.List;

public interface UserService {
    void register(User user);

    User login(String username, String password);

    void updateUser(User user);

    void deleteUser(Long id);

    List<User> getAllUsers();
}
