package com.auction.server.service;

import com.auction.exception.ValidationException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Art;
import com.auction.model.Item;
import com.auction.server.manager.AuctionManager;
import com.auction.server.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ItemServiceTest {

  private static class FakeItemRepository implements ItemRepository {
    private final Map<Long, Item> store = new HashMap<>();

    @Override
    public Map<Long, Item> load() {
      return new HashMap<>(store);
    }

    @Override
    public void save(Collection<Item> items) {
      store.clear();

      if (items != null) {
        for (Item item : items) {
          store.put(item.getId(), item);
        }
      }
    }
  }

  private FakeItemRepository fakeRepo;
  private ItemService itemService;
  private Item item;
  private Item item1;

  @BeforeEach
  void setup() {
    AuctionManager.getInstance().reset();
    fakeRepo = new FakeItemRepository();
    itemService = new ItemServiceImpl(fakeRepo);

    item = itemService.addItem("Electronics", "Laptop", "Gaming laptop", 1000, 10L);
    item1 = itemService.addItem("Art", "tranh", "sieu dep", 1000, 20L);
  }

  @AfterEach
  void tearDown() {
    AuctionManager.getInstance().reset();
  }

  @Test
  void testAddItemSuccess() {
    assertNotNull(item.getId());
    assertEquals("Laptop", item.getName());
    assertEquals(1000, item.getStartingPrice());
  }

  @Test
  void testGetItemByIdSuccess() {
    Optional<Item> found = itemService.getItemById(item.getId());

    assertTrue(found.isPresent());
    assertEquals(item.getName(), found.get().getName());
  }

  @Test
  void testGetItemByIdReturnsEmptyWhenNotFound() {
    Optional<Item> found = itemService.getItemById(999L);

    assertTrue(found.isEmpty());
  }

  @Test
  void testGetAllItemsReturnsAllItems() {
    List<Item> items = itemService.getAllItems();

    assertEquals(2, items.size());
  }

  @Test
  void testGetItemsByOwnerIdReturnsOnlyOwnedItems() {
    List<Item> ownedItems = itemService.getItemsByOwnerId(10L);

    assertEquals(1, ownedItems.size());
    assertEquals(item.getId(), ownedItems.get(0).getId());
  }

  @Test
  void testGetItemsByOwnerIdStillFiltersAfterReload() {
    itemService = new ItemServiceImpl(fakeRepo);

    List<Item> ownedItems = itemService.getItemsByOwnerId(20L);

    assertEquals(1, ownedItems.size());
    assertEquals(item1.getId(), ownedItems.get(0).getId());
  }

  @Test
  void testGetItemsByOwnerIdReturnsEmptyWhenOwnerNotFound() {
    List<Item> ownedItems = itemService.getItemsByOwnerId(999L);

    assertTrue(ownedItems.isEmpty());
  }

  @Test
  void testGetItemsByOwnerIdReturnsEmptyWhenOwnerNull() {
    List<Item> ownedItems = itemService.getItemsByOwnerId(null);

    assertTrue(ownedItems.isEmpty());
  }

  @Test
  void testDeleteItemRemovesItem() {
    itemService.deleteItem(item1.getId());
    assertTrue(itemService.getItemById(item1.getId()).isEmpty());
  }

  @Test
  void testDeleteItemForOwnerSuccess() {
    itemService.deleteItemForOwner(item1.getId(), item1.getOwnerId());

    assertTrue(itemService.getItemById(item1.getId()).isEmpty());
  }

  @Test
  void testDeleteItemForOtherOwnerThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.deleteItemForOwner(item1.getId(), 999L));
  }

  @Test
  void testDeleteItemWithExistingAuctionThrowsException() {
    AuctionManager.getInstance().upsertAuction(new Auction(99L, item1.getId(), item1.getStartingPrice(),
        LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2), AuctionStatus.OPEN));

    assertThrows(ValidationException.class, () -> itemService.deleteItem(item1.getId()));
  }

  @Test
  void testUpdateItemSuccess() {
    Item updated = new Art(item1.getId(), "Book", "Learn Java", 500, item1.getOwnerId());
    itemService.updateItem(item1.getId(), updated);

    Optional<Item> found = itemService.getItemById(item1.getId());

    assertTrue(found.isPresent());
    assertEquals("Book", found.get().getName());
    assertEquals(500, found.get().getStartingPrice());
  }

  @Test
  void testUpdateItemForOwnerSuccess() {
    Item updated = new Art(item1.getId(), "Book", "Learn Java", 500, item1.getOwnerId());
    itemService.updateItemForOwner(item1.getId(), updated, item1.getOwnerId());

    Optional<Item> found = itemService.getItemById(item1.getId());

    assertTrue(found.isPresent());
    assertEquals("Book", found.get().getName());
  }

  @Test
  void testUpdateItemForOtherOwnerThrowsException() {
    Item updated = new Art(item1.getId(), "Book", "Learn Java", 500, item1.getOwnerId());

    assertThrows(ValidationException.class, () -> itemService.updateItemForOwner(item1.getId(), updated, 999L));
  }

  @Test
  void testUpdateItemWithExistingAuctionThrowsException() {
    AuctionManager.getInstance().upsertAuction(new Auction(99L, item1.getId(), item1.getStartingPrice(),
        LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2), AuctionStatus.OPEN));
    Item updated = new Art(item1.getId(), "Book", "Learn Java", 500, item1.getOwnerId());

    assertThrows(ValidationException.class, () -> itemService.updateItem(item1.getId(), updated));
  }

  @Test
  void testUpdateNonExistingItemThrowsException() {
    Item updated = new Art(4L, "Book", "Learn Python", 500);

    assertThrows(ValidationException.class,
        () -> itemService.updateItem(999L, updated));
  }
  @Test
  void testAddItemEmptyNameThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.addItem("Art", "", "desc", 100, 10L));
  }

  @Test
  void testAddItemInvalidPriceThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.addItem("Art", "name", "desc", 0, 10L));
  }

  @Test
  void testAddItemInvalidTypeThrowsException() {
    assertThrows(ValidationException.class,
        () -> itemService.addItem("InvalidType", "name", "desc", 100, 10L));
  }

  @Test
  void testUpdateItemForOwnerCannotChangeOwner() {
    Item updated = new Art(item1.getId(), "Book", "Learn Java", 500, 999L);

    assertThrows(ValidationException.class,
        () -> itemService.updateItemForOwner(item1.getId(), updated, item1.getOwnerId()));
  }

  @Test
  void testConstructorRemovesLegacyItemsWithoutOwner() {
    FakeItemRepository repo = new FakeItemRepository();
    repo.store.put(1L, new Art(1L, "Legacy", "No owner", 100));
    repo.store.put(2L, new Art(2L, "Owned", "Has owner", 100, 10L));

    ItemService loadedService = new ItemServiceImpl(repo);

    assertTrue(loadedService.getItemById(1L).isEmpty());
    assertTrue(loadedService.getItemById(2L).isPresent());
    assertEquals(1, repo.store.size());
  }

  @Test
  void testAddItemNullOwnerThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.addItem("Art", "name", "desc", 100, null));
  }

  @Test
  void testGetItemByIdReturnsEmptyWhenIdNull() {
    assertTrue(itemService.getItemById(null).isEmpty());
  }

  @Test
  void testGetAllItemsReturnsCopyNotLiveList() {
    List<Item> snapshot = itemService.getAllItems();
    snapshot.clear();

    assertEquals(2, itemService.getAllItems().size());
  }

  @Test
  void testDeleteItemNullIdThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.deleteItem(null));
  }

  @Test
  void testDeleteItemMissingIdThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.deleteItem(999L));
  }

  @Test
  void testUpdateItemNullIdThrowsException() {
    Item updated = new Art(item1.getId(), "Book", "Learn Java", 500, item1.getOwnerId());

    assertThrows(ValidationException.class, () -> itemService.updateItem(null, updated));
  }

  @Test
  void testUpdateItemNullItemThrowsException() {
    assertThrows(ValidationException.class, () -> itemService.updateItem(item1.getId(), null));
  }
}

