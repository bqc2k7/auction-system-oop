package com.auction.repository;

import com.auction.model.Admin;
import com.auction.model.Bidder;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.util.AppConstant;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class UserRepositoryImpl implements UserRepository {

    private static final String FILE_PATH = AppConstant.USER_FILE;

    // =========================
    // SAVE
    // =========================
    @Override
    public void save(Collection<User> users) {
        File file = new File(FILE_PATH);

        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8)
        )) {

            for (User u : users) {
                if (u == null) continue;

                writer.write(String.join(",",
                        safe(u.getId()),
                        escape(u.getUsername()),
                        escape(u.getPassword()),
                        escape(u.getEmail()),
                        escape(u.getAddress()),
                        // ✅ FIX SỐ 1: Phải lưu thêm cái Role (Vai trò) xuống file CSV
                        escape(u.getRole())
                ));
                writer.newLine();
            }

        } catch (IOException e) {
            System.out.println("❌ Lỗi ghi file User: " + e.getMessage());
        }
    }

    // =========================
    // LOAD
    // =========================
    @Override
    public Map<Long, User> load() {
        Map<Long, User> users = new HashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return users;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)
        )) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                // ✅ FIX SỐ 2: Tăng mảng lên thành 6 phần tử vì có thêm cột Role
                String[] d = line.split(",", -1);
                if (d.length < 6) continue;

                try {
                    Long id = Long.parseLong(d[0]);
                    String username = unescape(d[1]);
                    String password = d[2];
                    String email = unescape(d[3]);
                    String address = unescape(d[4]);
                    String role = unescape(d[5]); // Lấy Role ra

                    User user;

                    // ✅ FIX SỐ 3: Dùng Switch-Case để đẻ đúng class con (Đa hình)
                    switch (role.toUpperCase()) {
                        case "ADMIN":
                            user = new Admin(id, username, password, email, address);
                            break;
                        case "SELLER":
                            user = new Seller(id, username, password, email, address);
                            break;
                        case "BIDDER":
                        default:
                            user = new Bidder(id, username, password, email, address);
                            break;
                    }

                    users.put(id, user);

                } catch (Exception e) {
                    System.out.println("⚠️ Bỏ dòng lỗi: " + line);
                }
            }

        } catch (IOException e) {
            System.out.println("❌ Lỗi đọc file User: " + e.getMessage());
        }

        return users;
    }

    // =========================
    // AUTO ID
    // =========================
    @Override
    public long getNextId() {
        Map<Long, User> users = load();
        return users.keySet().stream()
                .max(Long::compareTo)
                .orElse(0L) + 1;
    }

    // =========================
    // UTIL
    // =========================
    private String safe(Object o) {
        return o == null ? "" : o.toString();
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace(",", "\\,");
    }

    private String unescape(String s) {
        if (s == null) return "";
        return s.replace("\\,", ",");
    }
}