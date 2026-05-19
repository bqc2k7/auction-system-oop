package com.auction.server.repository;

import com.auction.model.Admin;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositoryImplTest {

  private static final Path DATA_DIR = Path.of(System.getProperty("user.home"), "data");
  private static final Path USERS_FILE = DATA_DIR.resolve("users.dat");
  private static final Path ITEMS_FILE = DATA_DIR.resolve("items.dat");
  private static final Path AUCTIONS_FILE = DATA_DIR.resolve("auctions.dat");
  private static final Path USERS_BACKUP = DATA_DIR.resolve("users.dat.test-backup");
  private static final Path ITEMS_BACKUP = DATA_DIR.resolve("items.dat.test-backup");
  private static final Path AUCTIONS_BACKUP = DATA_DIR.resolve("auctions.dat.test-backup");

  @BeforeEach
  void setupIsolatedDataFiles() throws IOException {
    Files.createDirectories(DATA_DIR);
    backupIfExists(USERS_FILE, USERS_BACKUP);
    backupIfExists(ITEMS_FILE, ITEMS_BACKUP);
    backupIfExists(AUCTIONS_FILE, AUCTIONS_BACKUP);
    Files.deleteIfExists(USERS_FILE);
    Files.deleteIfExists(ITEMS_FILE);
    Files.deleteIfExists(AUCTIONS_FILE);
  }

  @AfterEach
  void cleanup() throws IOException {
    Files.deleteIfExists(USERS_FILE);
    Files.deleteIfExists(ITEMS_FILE);
    Files.deleteIfExists(AUCTIONS_FILE);
    restoreIfBackedUp(USERS_BACKUP, USERS_FILE);
    restoreIfBackedUp(ITEMS_BACKUP, ITEMS_FILE);
    restoreIfBackedUp(AUCTIONS_BACKUP, AUCTIONS_FILE);
    if (Files.exists(DATA_DIR) && isDirectoryEmpty(DATA_DIR)) {
      Files.deleteIfExists(DATA_DIR);
    }
  }

  @Test
  void testItemRepositorySaveAndLoad() {
    ItemRepository repo = new ItemRepositoryImpl();
    Item item = new Electronics(7L, "Phone", "Flagship", 999.0, 3L);

    repo.save(List.of(item));
    Map<Long, Item> loaded = repo.load();

    assertEquals(1, loaded.size());
    assertEquals("Phone", loaded.get(7L).getName());
  }

  @Test
  void testAuctionRepositorySaveAndLoad() {
    AuctionRepository repo = new AuctionRepositoryImpl();
    Auction auction = new Auction(11L, 7L, 999.0, 50.0,
        LocalDateTime.now().plusHours(1),
        LocalDateTime.now().plusHours(2),
        AuctionStatus.OPEN);

    repo.save(List.of(auction));
    Map<Long, Auction> loaded = repo.load();

    assertEquals(1, loaded.size());
    assertEquals(7L, loaded.get(11L).getItemId());
  }

  @Test
  void testUserRepositoryLoadReturnsDefaultsWhenFileMissing() {
    UserRepository repo = new UserRepositoryImpl();

    Map<Long, User> users = repo.load();

    assertEquals(2, users.size());
    assertTrue(users.containsKey(1L));
    assertTrue(users.containsKey(2L));
  }

  @Test
  void testUserRepositorySaveAndLoad() {
    UserRepository repo = new UserRepositoryImpl();
    User user = new Bidder(99L, "tester", "hashed", "t@example.com", "HN");

    repo.save(List.of(user));
    Map<Long, User> loaded = repo.load();

    // load() ensures a default Admin exists when the saved file has none
    assertEquals(2, loaded.size());
    assertEquals("tester", loaded.get(99L).getUsername());
    assertTrue(loaded.get(1L) instanceof Admin);
  }

  @Test
  void testUserRepositoryDefaultAdminBootstrapIsPersistedAndIdempotent() {
    UserRepository repo = new UserRepositoryImpl();

    Map<Long, User> firstLoad = repo.load();
    Map<Long, User> secondLoad = repo.load();

    assertEquals(firstLoad.size(), secondLoad.size());
    assertTrue(Files.exists(USERS_FILE));
    assertTrue(secondLoad.get(1L) instanceof Admin);
    assertEquals("ChungBui", secondLoad.get(1L).getUsername());
    assertEquals(1, secondLoad.values().stream().filter(user -> user instanceof Admin).count());
  }

  private void backupIfExists(Path source, Path backup) throws IOException {
    Files.deleteIfExists(backup);
    if (Files.exists(source)) {
      Files.move(source, backup, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private void restoreIfBackedUp(Path backup, Path target) throws IOException {
    if (Files.exists(backup)) {
      Files.move(backup, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private boolean isDirectoryEmpty(Path directory) throws IOException {
    try (var stream = Files.list(directory)) {
      return stream.findAny().isEmpty();
    }
  }
}
