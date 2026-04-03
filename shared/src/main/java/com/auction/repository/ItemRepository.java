package com.auction.repository;

import com.auction.model.Item;

import java.io.*;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;


public class ItemRepository {

    public static final String FILE_PATH = "shared/data/item.csv";

    private Map<Long, Item> itemsCache;
    private long currentMaxId;

    public ItemRepository() {
        this.itemsCache = loadFromFile();
        this.currentMaxId = calculateInitialMaxId();
    }

    public Item createItem(String name, String description, double startingPrice) {
        currentMaxId++;

        Item item = new Item(currentMaxId, name, description, startingPrice);

        itemsCache.put(currentMaxId, item);
        saveToFile(itemsCache.values());

        return item;
    }

    public Map<Long, Item> getAllItems() {
        return itemsCache;
    }

    private void saveToFile(Collection<Item> items) {
        File file = new File(FILE_PATH);
        file.getParentFile().mkdirs();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {

            for (Item item : items) {
                writer.write(String.join(",",
                        safe(item.getId()),
                        safe(item.getName()),
                        safe(item.getDescription()),
                        safe(item.getStartingPrice())
                ));
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("❌ Lỗi ghi file: " + e.getMessage());
        }
    }

    private Map<Long, Item> loadFromFile() {
        Map<Long, Item> items = new HashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return items;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;

            while((line = reader.readLine()) != null) {
                String[] d = line.split(",");

                if (d.length < 4) continue;

                try {
                    long id = Long.parseLong(d[0]);
                    double price = Double.parseDouble(d[3]);

                    items.put(id, new Item(
                            id,
                            d[1],
                            d[2],
                            price
                    ));
                } catch (Exception ignore) {

                }
            }
        } catch (IOException e) {
            System.out.println("❌ Lỗi đọc file: " + e.getMessage());
        }

        return items;
    }

    public long calculateInitialMaxId() {
        if (itemsCache.isEmpty()) {
            return 0L;
        }

        long max = 0L;
        for (Long id : itemsCache.keySet()) {
            if (id > max) {
                max = id;
            }
        }

        return max;
    }

    private String safe (Object obj) {
        return obj == null ? "" : obj.toString();
    }
}
