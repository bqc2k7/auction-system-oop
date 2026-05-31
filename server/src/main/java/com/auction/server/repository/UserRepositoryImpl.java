package com.auction.server.repository;

import com.auction.model.Admin;
import com.auction.model.Bidder;
import com.auction.model.User;
import com.auction.server.util.PasswordUtil;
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

public class UserRepositoryImpl implements UserRepository {

  private static final String FILE_PATH = AppConstant.USER_FILE.toString();

  // =========================
  // SAVE
  // =========================
  @Override
  public synchronized void save(Collection<User> users) {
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

      // Save the whole collection directly
      oos.writeObject(new ArrayList<>(users));

    } catch (IOException e) {
      System.out.println("❌ Error writing User file: " + e.getMessage());
    }
  }

  // =========================
  // LOAD
  // =========================
  @Override
  public Map<Long, User> load() {
    Map<Long, User> users = new HashMap<>();
    File file = new File(FILE_PATH);

    if (!file.exists()) {
      Map<Long, User> defaultUsers = defaultUsers();
      save(defaultUsers.values());
      return defaultUsers;
    }

    try (ObjectInputStream ois =
             new ObjectInputStream(new FileInputStream(file))) {

      List<User> list = (List<User>) ois.readObject();

      for (User u : list) {
        if (u != null && u.getId() != null) {
          users.put(u.getId(), u);
        }
      }

    } catch (IOException | ClassNotFoundException e) {
      System.out.println("❌ Error reading User file: " + e.getMessage());
    }

    // Ensure the default Admin always exists
    boolean hasAdmin = users.values().stream().anyMatch(u -> u instanceof Admin);
    if (!hasAdmin) {
      users.put(1L, new Admin(1L, "ChungBui", PasswordUtil.hashPassword("123456"), "chung@vnu.edu.vn", "Ha Noi"));
      save(users.values()); // Save to file so it's persisted
    }

    return users;
  }

  // =========================
  // Default
  // =========================
  private Map<Long, User> defaultUsers() {
    Map<Long, User> users = new HashMap<>();

    users.put(1L, new Admin(1L, "ChungBui", PasswordUtil.hashPassword("123456"), "chung@vnu.edu.vn", "Ha Noi"));
    users.put(2L, new Bidder(2L, "heheboi", PasswordUtil.hashPassword("7129ab8d"), "bqc2k70@gmail.com", "ha noi"));

    return users;
  }
}