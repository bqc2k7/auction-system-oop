package com.auction.server.service;

import com.auction.exception.AuthenticationException;
import com.auction.exception.ValidationException;
import com.auction.model.Admin;
import com.auction.model.Bidder;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.server.repository.UserRepository; // ✅ Đổi import sang Interface
import com.auction.server.util.PasswordUtil;
import com.auction.server.validator.UserValidator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserServiceImpl implements UserService {

    private final Map<Long, User> users;
    private final Map<String, User> usernameIndex;
    private final Map<Long, Boolean> activeSessions;

  // ✅ LỖI NGHIÊM TRỌNG ĐÃ SỬA: Phải khai báo bằng Interface (UserRepository),
  // KHÔNG khai báo bằng Impl
  private final UserRepository repo;

    public UserServiceImpl(UserRepository repo) {
        this.repo = repo;

        users = new ConcurrentHashMap<>(repo.load());
        usernameIndex = new ConcurrentHashMap<>();
        activeSessions = new ConcurrentHashMap<>();

        for (User u : users.values()) {
            usernameIndex.put(u.getUsername().toLowerCase(), u);
        }
    }

    // Trong file UserServiceImpl.java

    public synchronized void register(User user) {
        // 1. Kiểm tra Dữ liệu cơ bản (trước khi xin ID)
        UserValidator.validateRegister(user);

        // 2. Chặn trùng Username
        if (usernameIndex.containsKey(user.getUsername().toLowerCase())) {
            throw new ValidationException("Username đã tồn tại");
        }

        // 3. XIN THỦ KHO CẤP SỐ ID MỚI (CHỐT HẠ LÀ Ở ĐÂY)
        // Tự sinh ID dựa trên số ID tĩnh đang có trên RAM
        long newId = users.isEmpty() ? 1L : java.util.Collections.max(users.keySet()) + 1L;
        user.setId(newId);

        // 4. Kiểm tra an toàn lần cuối xem có đụng hàng ID không
        if (users.containsKey(user.getId())) {
            throw new ValidationException("Hệ thống lỗi cấp phát ID trùng lặp!");
        }

        // 5. Mã hóa và Lưu kho
        user.setPassword(PasswordUtil.hashPassword(user.getPassword()));
        users.put(user.getId(), user);
        usernameIndex.put(user.getUsername().toLowerCase(), user);
        repo.save(new ArrayList<>(users.values()));
    }

    @Override
    public synchronized User login(String username, String password) {
        UserValidator.validateLogin(username, password);

        User user = usernameIndex.get(username.toLowerCase());
        if (user == null) {
            throw new AuthenticationException("Tài khoản không tồn tại trong hệ thống!");
        }

        if (user.isBanned()) {
            throw new AuthenticationException("Tài khoản này đã bị khóa!");
        }

        String hashed = PasswordUtil.hashPassword(password);
        if (!user.getPassword().equals(hashed)) {
            throw new AuthenticationException("Sai mật khẩu!");
        }

        if (activeSessions.containsKey(user.getId())) {
            throw new AuthenticationException("Tài khoản này đang được đăng nhập ở phiên khác!");
        }

        activeSessions.put(user.getId(), Boolean.TRUE);
        return user; // Nếu vượt qua hết các chốt chặn thì trả về user
    }

    @Override
    public void releaseSession(Long userId) {
        if (userId != null) {
            activeSessions.remove(userId);
        }
    }

    // =========================
    // Delete
    // =========================

    @Override
    public void deleteUser(Long id) {
        if (id == null) {
            throw new ValidationException("Id cannot be null");
        }

        User removed = users.remove(id);

        if (removed == null) {
            throw new ValidationException("User not found");
        }

        usernameIndex.remove(removed.getUsername().toLowerCase());

        repo.save(new ArrayList<>(users.values()));
    }

    // =========================
    // Delete
    // =========================

    @Override
    public void updateUser(Long id, String name, String password,
                           String email, String address) {
        UserValidator.validateUpdate(id, name, password, email, address);

        String normalizedName = name.toLowerCase();

        users.compute(id, (key, old) -> {
            if (old == null) {
                throw new ValidationException("User not found");
            }

      User existingUser = usernameIndex.get(normalizedName);
      if (existingUser != null && !existingUser.getId().equals(id)) {
        throw new ValidationException("Username đã tồn tại");
      }

            usernameIndex.remove(old.getUsername().toLowerCase());

            String hashedPassword = PasswordUtil.hashPassword(password);
            User updatedUser;

            switch (old.getRole()) {
                case "ADMIN":
                    updatedUser = new Admin(id, name, hashedPassword, email, address);
                    break;
                case "BIDDER":
                    updatedUser = new Bidder(id, name, hashedPassword, email, address);
                    break;
                case "SELLER":
                    updatedUser = new Seller(id, name, hashedPassword, email, address);
                    break;
                default:
                    throw new IllegalStateException("Unknown user role");
            }

            usernameIndex.put(normalizedName, updatedUser);
            return updatedUser;
        });
        repo.save(new ArrayList<>(users.values()));
    }

    // =========================
    // GET ALL USERS
    // =========================

    @Override
    public Collection<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }

    @Override
    public void setBanned(Long userId, boolean banned) {
        if (userId == null) {
            throw new ValidationException("User ID cannot be null");
        }
        User user = users.get(userId);
        if (user == null) {
            throw new ValidationException("User not found");
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new ValidationException("Cannot ban an admin");
        }
        user.setBanned(banned);
        repo.save(new ArrayList<>(users.values()));
    }
}
