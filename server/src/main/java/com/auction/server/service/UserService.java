package com.auction.server.service;

import com.auction.model.User;

import java.util.Collection;

public interface UserService {
  void register(User user);

  User login(String username, String password);

  void releaseSession(Long userId);

  void deleteUser(Long id);

  void updateUser(Long id, String name, String password, String email, String address);

  Collection<User> getAllUsers();

  void setBanned(Long userId, boolean banned);
}