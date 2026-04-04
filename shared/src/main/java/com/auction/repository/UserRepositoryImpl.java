package com.auction.repository;

import com.auction.model.User;
import com.auction.util.AppConstant; // ✅ BƯỚC 1: Import AppConstant

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class UserRepositoryImpl implements UserRepository {

    // ✅ BƯỚC 2: Gọi hằng số ra dùng, không gõ chữ "shared/data/users.csv" nữa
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
                        escape(u.getAddress())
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

                String[] d = line.split(",", -1);
                if (d.length < 5) continue;

                try {
                    Long id = Long.parseLong(d[0]);
                    User user = new User(
                            id,
                            unescape(d[1]),
                            d[2],
                            unescape(d[3]),
                            unescape(d[4])
                    );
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