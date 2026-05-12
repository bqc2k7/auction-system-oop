package com.auction.server.repository;

import com.auction.model.Auction;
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

public class AuctionRepositoryImpl implements AuctionRepository {
  private static final String FILE_PATH = AppConstant.AUCTION_FILE.toString();

  // =========================
  // SAVE
  // =========================
  @Override
  public synchronized void save(Collection<Auction> auctions) {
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

      // Save entire object graph (Auction + Bids inside)
      oos.writeObject(new ArrayList<>(auctions));

    } catch (IOException e) {
      System.err.println("❌ Error writing Auction file: " + e.getMessage());
    }
  }

  // =========================
  // LOAD
  // =========================
  @Override
  public Map<Long, Auction> load() {
    Map<Long, Auction> auctions = new HashMap<>();
    File file = new File(FILE_PATH);

    if (!file.exists()) {
      return auctions;
    }

    try (ObjectInputStream ois =
             new ObjectInputStream(new FileInputStream(file))) {

      List<Auction> list = (List<Auction>) ois.readObject();

      for (Auction auction : list) {
        if (auction != null && auction.getId() != null) {
          auctions.put(auction.getId(), auction);
        }
      }

    } catch (IOException | ClassNotFoundException e) {
      System.err.println("❌ Error reading Auction file: " + e.getMessage());
    }

    return auctions;
  }
}
