package com.auction.server.repository;

import com.auction.model.Item;
import com.auction.util.AppConstant;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemRepositoryImpl implements ItemRepository {

  private static final String FILE_PATH = AppConstant.ITEM_FILE.toString();

  // =========================
  // SAVE
  // =========================
  @Override
  public synchronized void save(Collection<Item> items) {
    File file = new File(FILE_PATH);

    File parent = file.getParentFile();
    if (parent != null && !parent.exists()) {
      boolean success = parent.mkdirs();
      if (!success) {
        System.err.println("Could not create directory: " + parent);
      }
    }

    try (ObjectOutputStream oos =
             new ObjectOutputStream(new FileOutputStream(file))) {

      // Save whole collection directly
      oos.writeObject(new ArrayList<>(items));

    } catch (IOException e) {
      System.out.println("❌ Error writing Item file: " + e.getMessage());
    }
  }

  // =========================
  // LOAD
  // =========================
  @Override
  public Map<Long, Item> load() {
    Map<Long, Item> items = new HashMap<>();
    File file = new File(FILE_PATH);

    if (!file.exists()) {
      return items;
    }

    try (ObjectInputStream ois =
             new ObjectInputStream(new FileInputStream(file))) {

      List<Item> list = (List<Item>) ois.readObject();

      for (Item item : list) {
        if (item != null && item.getId() != null) {
          items.put(item.getId(), item);
        }
      }

    } catch (IOException | ClassNotFoundException e) {
      System.out.println("❌ Error reading Item file: " + e.getMessage());
    }

    return items;
  }
}
