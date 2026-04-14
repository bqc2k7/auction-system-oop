package com.auction.service;

import com.auction.exception.AuthenticationException;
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

    // Trong file UserServiceImpl.java

    public synchronized void register(User user) {
        // 1. Kiểm tra Dữ liệu cơ bản (trước khi xin ID)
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

        // 2. Chặn trùng Username
        if (usernameIndex.containsKey(user.getUsername().toLowerCase())) {
            throw new RuntimeException("Username đã tồn tại");
        }

        // 3. XIN THỦ KHO CẤP SỐ ID MỚI (CHỐT HẠ LÀ Ở ĐÂY)
        // Tự sinh ID dựa trên số ID tĩnh đang có trên RAM
        long newId = users.isEmpty() ? 1L : java.util.Collections.max(users.keySet()) + 1L;
        user.setId(newId);

        // 4. Kiểm tra an toàn lần cuối xem có đụng hàng ID không
        if (users.containsKey(user.getId())) {
            throw new RuntimeException("Hệ thống lỗi cấp phát ID trùng lặp!");
        }

        // 5. Mã hóa và Lưu kho
        user.setPassword(hashPassword(user.getPassword()));
        users.put(user.getId(), user);
        usernameIndex.put(user.getUsername().toLowerCase(), user);
        repo.save(users.values());
    }

// XÓA BỎ HÀM `validateUser` đi vì mình đã gộp mẹ nó vào trong register rồi cho nó chạy mượt mà.

    @Override
    public User login(String username, String password) {
        if (username == null || password == null || username.isBlank() || password.isBlank()) {
            throw new AuthenticationException("Tên đăng nhập và mật khẩu không được để trống!");
        }

        User user = usernameIndex.get(username.toLowerCase());
        if (user == null) {
            throw new AuthenticationException("Tài khoản không tồn tại trong hệ thống!");
        }

        String hashed = hashPassword(password);
        if (!user.getPassword().equals(hashed)) {
            throw new AuthenticationException("Sai mật khẩu!");
        }

        return user; // Nếu vượt qua hết các chốt chặn thì trả về user
    }

    

    private String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }
}