package com.auction.repository;

import com.auction.model.User;

import java.io.*;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class UserRepository {

    private static final String FILE_PATH = "shared/data/users.csv";

    public void save(Collection<User> users) {
        File file = new File(FILE_PATH);
        file.getParentFile().mkdirs();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {

            for (User u : users) {
                writer.write(String.join(",",
                        safe(u.getId()),
                        safe(u.getUsername()),
                        safe(u.getPassword()),
                        safe(u.getEmail()),
                        safe(u.getAddress())
                ));
                writer.newLine();
            }

        } catch (IOException e) {
            System.out.println("❌ Lỗi ghi file: " + e.getMessage());
        }
    }


    public Map<Long, User> load() {
        Map<Long, User> users = new HashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return users;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;

            while ((line = reader.readLine()) != null) {
                String[] d = line.split(",");

                if (d.length < 5) continue;

                try {
                    Long id = Long.parseLong(d[0]);

                    users.put(id, new User(
                            id,
                            d[4],
                            d[3],
                            d[2],
                            d[1]
                    ));
                } catch (Exception ignore) {
                    // bỏ dòng lỗi
                }
            }

        } catch (IOException e) {
            System.out.println("❌ Lỗi đọc file: " + e.getMessage());
        }

        return users;
    }

    private String safe(Object o) {
        return o == null ? "" : o.toString();
    }
}