package com.auction.repository;

import com.auction.model.*;
import com.auction.util.AppConstant;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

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

                List<String> d = parseLine(line);
                if (d.size() < 5) continue;

                try{
                    Long id = Long.parseLong(d.get(0));
                    String name = unescape(d.get(1));
                    String description = unescape(d.get(2));
                    double startingPrice = Double.parseDouble(d.get(3));
                    String type = unescape(d.get(4));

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
        return s.replace("\\", "\\\\")   // escape backslash FIRST
                .replace(",", "\\,");
    }

    private String unescape(String s) {
        return s.replace("\\,", ",")
                .replace("\\\\", "\\");
    }

    //Proper parser (NOT split)
    private List<String> parseLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean escaping = false;

        for (char c : line.toCharArray()) {
            if (escaping) {
                current.append(c);
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else if (c == ',') {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        result.add(current.toString());
        return result;
    }
}
