package com.auction.service;

import com.auction.model.User;
import com.auction.repository.UserRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserService {

    private final Map<Long, User> users;
    private final Map<String, User> usernameIndex; // tối ưu O(1)
    private final UserRepository repo = new UserRepository();

    public UserService() {
        users = new ConcurrentHashMap<>(repo.load());
        usernameIndex = new ConcurrentHashMap<>();

        // build index
        for (User u : users.values()) {
            usernameIndex.put(u.getUsername().toLowerCase(), u);
        }
    }

    public synchronized void register(User user) {
        validateUser(user);

        if (users.containsKey(user.getId())) {
            throw new RuntimeException("ID đã tồn tại");
        }

        if (usernameIndex.containsKey(user.getUsername().toLowerCase())) {
            throw new RuntimeException("Username đã tồn tại");
        }

        user.setPassword(hashPassword(user.getPassword()));

        users.put(user.getId(), user);
        usernameIndex.put(user.getUsername().toLowerCase(), user);

        repo.save(users.values());
    }

    public User login(String username, String password) {
        if (username == null || password == null) return null;

        User user = usernameIndex.get(username.toLowerCase());
        if (user == null) return null;

        String hashed = hashPassword(password);
        return user.getPassword().equals(hashed) ? user : null;
    }

    private void validateUser(User user) {
        if (user == null || user.getId() == null) {
            throw new RuntimeException("User không hợp lệ");
        }

        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new RuntimeException("Username rỗng");
        }

        if (user.getEmail() == null || !user.getEmail().contains("@")) {
            throw new RuntimeException("Email không hợp lệ");
        }
    }

    private String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }
}