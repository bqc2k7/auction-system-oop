package com.auction.server.service;

import com.auction.exception.AuthenticationException;
import com.auction.model.Admin;
import com.auction.model.Bidder;
import com.auction.model.User;
import com.auction.server.repository.UserRepository; // ✅ Đổi import sang Interface
import com.auction.server.repository.UserRepositoryImpl;
import com.auction.util.AppConstant; // ✅ Import AppConstant

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserServiceImpl implements UserService {

  private final Map<Long, User> users;
  private final Map<String, User> usernameIndex;

  // ✅ LỖI NGHIÊM TRỌNG ĐÃ SỬA: Phải khai báo bằng Interface (UserRepository), KHÔNG khai báo bằng Impl
  private final UserRepository repo;

  public UserServiceImpl(UserRepository repo) {
    this.repo = repo;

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
      throw new IllegalArgumentException(
          AppConstant.ERR_PASSWORD_INVALID
              + " (ít nhất "
              + AppConstant.PASSWORD_MIN_LENGTH
              + " ký tự)"
      );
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
    repo.save(new ArrayList<>(users.values()));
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

  // SHA-256 tạo hash 256-bit ổn định và khó đảo ngược hơn
// String.hashCode().
//
// Không dùng hashCode() cho password vì:
// - collision dễ xảy ra
// - output nhỏ (32-bit)
// - không thiết kế cho cryptography
//
// Production nên dùng thuật toán password hashing chuyên dụng
// như bcrypt, scrypt hoặc Argon2.
  private String hashPassword(String password) {
    try {
      MessageDigest md =
          MessageDigest.getInstance("SHA-256");

      byte[] hashBytes =
          md.digest(
              password.getBytes(
                  StandardCharsets.UTF_8
              )
          );

      StringBuilder sb =
          new StringBuilder();

      for (byte b : hashBytes) {
        sb.append(
            String.format("%02x", b)
        );
      }

      return sb.toString();

    } catch (NoSuchAlgorithmException e) {

      throw new RuntimeException(
          "SHA-256 algorithm not found",
          e
      );
    }
  }

  // =========================
  // Delete
  // =========================

  @Override
  public void deleteUser(Long id) {
    if (id == null) {
      throw new IllegalArgumentException("Id cannot be null");
    }

    User removed = users.remove(id);

    if (removed == null) {
      throw new IllegalArgumentException("User not found");
    }
    repo.save(new ArrayList<>(users.values()));
  }

  // =========================
  // Delete
  // =========================

  @Override
  public void updateUser(Long id, String name, String password,
                         String email, String address) {
    if (id == null) {
      throw new IllegalArgumentException("Id cannot be null");
    }

    if (name == null || password == null || email == null || address == null) {
      throw new IllegalArgumentException("Fields must not be null");
    }

    users.compute(id, (key, old) -> {
      if (old == null) {
        throw new IllegalArgumentException("User not found");
      }

      switch (old.getRole()) {
        case "ADMIN":
          return new Admin(id, name, password, email, address);
        case "BIDDER":
          return new Bidder(id, name, password, email, address);
        default:
          throw new IllegalStateException("Unknown user role");
      }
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
}