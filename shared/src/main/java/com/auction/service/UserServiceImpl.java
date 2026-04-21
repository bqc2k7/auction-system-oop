package com.auction.service;

import com.auction.exception.AuthenticationException;
import com.auction.model.Admin;
import com.auction.model.Bidder;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.repository.UserRepository;
import com.auction.repository.UserRepositoryImpl;
import com.auction.util.AppConstant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserServiceImpl implements UserService {

    private final Map<Long, User> users;
    private final Map<String, User> usernameIndex;
    private final UserRepository repo = new UserRepositoryImpl();

    public UserServiceImpl() {
        users = new ConcurrentHashMap<>(repo.load());
        usernameIndex = new ConcurrentHashMap<>();

        for (User user : users.values()) {
            usernameIndex.put(user.getUsername().toLowerCase(), user);
        }
    }

    @Override
    public synchronized void register(User user) {
        validateUserForWrite(user);

        String normalizedUsername = normalizeUsername(user.getUsername());
        if (usernameIndex.containsKey(normalizedUsername)) {
            throw new RuntimeException("Username đã tồn tại");
        }

        long newId = users.isEmpty() ? 1L : java.util.Collections.max(users.keySet()) + 1L;
        user.setId(newId);
        user.setPassword(hashPassword(user.getPassword()));

        User storedUser = copyUser(user);
        users.put(storedUser.getId(), storedUser);
        usernameIndex.put(normalizedUsername, storedUser);
        repo.save(users.values());
    }

    @Override
    public User login(String username, String password) {
        if (username == null || password == null || username.isBlank() || password.isBlank()) {
            throw new AuthenticationException("Tên đăng nhập và mật khẩu không được để trống");
        }

        User user = usernameIndex.get(normalizeUsername(username));
        if (user == null) {
            throw new AuthenticationException("Tài khoản không tồn tại trong hệ thống");
        }

        String hashed = hashPassword(password);
        if (!user.getPassword().equals(hashed)) {
            throw new AuthenticationException("Sai mật khẩu");
        }

        return copyUser(user);
    }

    @Override
    public synchronized void updateUser(User user) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("User is required");
        }
        validateUserForWrite(user);

        User existing = users.get(user.getId());
        if (existing == null) {
            throw new IllegalArgumentException("User not found: " + user.getId());
        }

        String normalizedUsername = normalizeUsername(user.getUsername());
        User collision = usernameIndex.get(normalizedUsername);
        if (collision != null && !collision.getId().equals(user.getId())) {
            throw new IllegalArgumentException("Username đã tồn tại");
        }

        usernameIndex.remove(normalizeUsername(existing.getUsername()));

        User storedUser = copyUser(user);
        if (!storedUser.getPassword().equals(existing.getPassword())) {
            storedUser.setPassword(hashPassword(storedUser.getPassword()));
        }

        users.put(storedUser.getId(), storedUser);
        usernameIndex.put(normalizedUsername, storedUser);
        repo.save(users.values());
    }

    @Override
    public synchronized void deleteUser(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("User id is required");
        }

        User removed = users.remove(id);
        if (removed == null) {
            throw new IllegalArgumentException("User not found: " + id);
        }

        usernameIndex.remove(normalizeUsername(removed.getUsername()));
        repo.save(users.values());
    }

    @Override
    public List<User> getAllUsers() {
        List<User> result = new ArrayList<>();
        for (User user : users.values()) {
            result.add(copyUser(user));
        }
        return result;
    }

    private void validateUserForWrite(User user) {
        if (user == null) {
            throw new RuntimeException(AppConstant.ERR_USER_NULL);
        }
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new RuntimeException(AppConstant.ERR_USERNAME_EMPTY);
        }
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

    private String normalizeUsername(String username) {
        return username.toLowerCase();
    }

    private String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }

    private User copyUser(User user) {
        if (user instanceof Admin) {
            return new Admin((Admin) user);
        }
        if (user instanceof Seller) {
            return new Seller((Seller) user);
        }
        if (user instanceof Bidder) {
            return new Bidder((Bidder) user);
        }
        throw new IllegalArgumentException("Unsupported user type: " + user.getClass().getName());
    }
}
