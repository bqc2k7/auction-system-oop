package com.auction.service;

import com.auction.model.User;
import com.auction.repository.UserRepository; // ✅ Đổi import sang Interface
import com.auction.repository.UserRepositoryImpl;
import com.auction.util.AppConstant; // ✅ Import AppConstant

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserServiceImpl implements UserService {

    private final Map<Long, User> users;
    private final Map<String, User> usernameIndex;

    // ✅ LỖI NGHIÊM TRỌNG ĐÃ SỬA: Phải khai báo bằng Interface (UserRepository), KHÔNG khai báo bằng Impl
    private final UserRepository repo = new UserRepositoryImpl();

    public UserServiceImpl() {
        users = new ConcurrentHashMap<>(repo.load());
        usernameIndex = new ConcurrentHashMap<>();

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
        // Có thể dùng AppConstant.ERR_USER_NULL ở đây luôn cho ngầu
        if (user == null || user.getId() == null) {
            throw new RuntimeException(AppConstant.ERR_USER_NULL);
        }

        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new RuntimeException(AppConstant.ERR_USERNAME_EMPTY);
        }

        // ✅ ỐP ĐIỀU KIỆN APP CONSTANT VÀO KIỂM TRA ĐỘ DÀI
        if (user.getUsername().length() < AppConstant.USERNAME_MIN_LENGTH) {
            throw new RuntimeException("Username phải có ít nhất " + AppConstant.USERNAME_MIN_LENGTH + " ký tự");
        }

        if (user.getPassword() == null || user.getPassword().length() < AppConstant.PASSWORD_MIN_LENGTH) {
            throw new RuntimeException(AppConstant.ERR_PASSWORD_INVALID + " (Ít nhất " + AppConstant.PASSWORD_MIN_LENGTH + " ký tự)");
        }

        if (user.getEmail() == null || !user.getEmail().contains("@")) {
            throw new RuntimeException(AppConstant.ERR_EMAIL_INVALID);
        }
    }

    private String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }
}