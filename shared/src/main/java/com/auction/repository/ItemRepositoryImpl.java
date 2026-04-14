package com.auction.repository;

import com.auction.model.*;
import com.auction.util.AppConstant;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ItemRepositoryImpl implements ItemRepository{

    private static final String FILE_PATH = AppConstant.ITEM_FILE;

    // =========================
    // SAVE
    // =========================
    @Override
    public void save(Collection<Item> items) {
        File file = new File(FILE_PATH);

        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            boolean success = parent.mkdirs();
            if (!success) {
                System.err.println("Could not create directory: " + parent);
            }
        }

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8)
        )) {

            for (Item item : items) {
                if (item == null) continue;
                writer.write(String.join(",",
                        safe(item.getId()),
                        escape(item.getName()),
                        escape(item.getDescription()),
                        safe(item.getStartingPrice()),
                        escape(item.getItemType())
                ));
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("❌ Lỗi ghi file Item: " + e.getMessage());
        }
    }

    // =========================
    // LOAD
    // =========================
    @Override
    public Map<Long, Item> load() {
        Map<Long, Item> items = new HashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return items;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                String[] d = line.split(",", -1);
                if (d.length < 5) continue;

                try{
                    Long id = Long.parseLong(d[0]);
                    String name = unescape(d[1]);
                    String description = unescape(d[2]);
                    double startingPrice = Double.parseDouble(d[3]);
                    String type = unescape(d[4]);

                    Item item;

                    // ✅ Dùng Switch-Case để đẻ đúng class con (Đa hình)
                    switch (type.toUpperCase()){
                        case "ART":
                            item = new Art(id, name, description, startingPrice);
                            break;
                        case "ELECTRONICS":
                            item = new Electronics(id, name, description, startingPrice);
                            break;
                        case "VEHICLE":
                            item = new Vehicle(id, name, description, startingPrice);
                            break;
                        default:
                            throw new IllegalArgumentException("Unknown type: " + type);
                    }
                    items.put(id, item);
                } catch (Exception e) {
                    System.out.println("⚠️ Bỏ dòng lỗi: " + line);
                }
            }
        } catch (IOException e) {
            System.out.println("❌ Lỗi đọc file Item: " + e.getMessage());
        }

        return items;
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
