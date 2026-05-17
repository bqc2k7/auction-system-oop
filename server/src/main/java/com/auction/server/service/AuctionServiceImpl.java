package com.auction.server.service;

import com.auction.exception.ValidationException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.AutoBid;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.server.manager.AuctionManager;
import com.auction.server.manager.AutoBidManager;
import com.auction.server.repository.AuctionRepository;


import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import com.auction.server.validator.AuctionValidator;
import com.auction.util.BidIncrementUtil;

public class AuctionServiceImpl implements AuctionService {
  private final AuctionManager manager = AuctionManager.getInstance();
  private final AutoBidManager autoBidManager = AutoBidManager.getInstance();
  private final AuctionRepository auctionRepository;
  private final ItemService itemService;

  // DANH SÁCH OBSERVER (Dùng CopyOnWriteArraySet để an toàn trong Đa luồng)
  private final Set<AuctionObserver> observers = new CopyOnWriteArraySet<>();

  public AuctionServiceImpl(AuctionRepository auctionRepository) {
    this(auctionRepository, null);
  }

  public AuctionServiceImpl(AuctionRepository auctionRepository, ItemService itemService) {
    this.auctionRepository = auctionRepository;
    this.itemService = itemService;

    //LOAD INTO MANAGER (single source of truth)
    if (auctionRepository != null) {
      Map<Long, Auction> loaded = auctionRepository.load();
      if (loaded != null) {
        for (Auction a : loaded.values()) {
          manager.upsertAuction(a);
        }
      }
    }
  }

  // --- CÁC HÀM QUẢN LÝ OBSERVER ---
  @Override
  public void addObserver(AuctionObserver observer) {
    if (observer != null) {
      observers.add(observer);
    }
  }

  @Override
  public void removeObserver(AuctionObserver observer) {
    observers.remove(observer);
  }

  private void notifyObservers(Long auctionId, Long bidderId, double newPrice) {
    for (AuctionObserver observer : observers) {
      try {
        observer.onBidPlaced(auctionId, bidderId, newPrice);
      } catch (Exception e) {
        System.out.println("[Cảnh báo] Lỗi khi gửi thông báo cho Observer: " + e.getMessage());
      }
    }
  }

  private void notifyOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader) {
    for (AuctionObserver observer : observers) {
      observer.onAutoBidOutbid(auctionId, userId, currentPrice, isLeader);
    }
  }

  @Override
  public void notifyAuctionUpdated(Long auctionId, String eventType) {
    for (AuctionObserver observer : observers) {
      try {
        observer.onAuctionUpdated(auctionId, eventType);
      } catch (Exception e) {
        System.out.println("[Cảnh báo] Lỗi khi gửi thông báo cập nhật auction: " + e.getMessage());
      }
    }
  }
  // =========================
  // CREATE
  // =========================

  @Override
  public Auction createAuction(Long itemId, LocalDateTime startTime,
                               LocalDateTime endTime,
                               double minStep,
                               Long creatorUserId,
                               String creatorRole) {
    if (itemService == null) {
      throw new ValidationException("Item service is required");
    }

    boolean itemExists = itemService.getItemById(itemId).isPresent();

    AuctionValidator.validateCreateAuction(itemId, itemExists, startTime, endTime);
    if (minStep <= 0) {
      throw new ValidationException("Minimum step must be greater than 0");
    }
    if (creatorUserId == null) {
      throw new ValidationException("Creator user id cannot be null");
    }
    if (creatorRole == null || creatorRole.isBlank()) {
      throw new ValidationException("Creator role cannot be null");
    }

    Item item = itemService.getItemById(itemId)
        .orElseThrow(() -> new ValidationException("Item not found: " + itemId));

    if ("SELLER".equals(creatorRole) && !creatorUserId.equals(item.getOwnerId())) {
      throw new ValidationException("Unauthorized: item does not belong to seller");
    }

    if (manager.getAllAuctions().stream()
        .anyMatch(auction -> itemId.equals(auction.getItemId()))) {
      throw new ValidationException("Item already has an auction");
    }

    long newId = manager.getAllAuctions().stream()
        .map(Auction::getId)
        .filter(existingId -> existingId != null)
        .max(Long::compareTo)
        .orElse(0L) + 1L;

    // Scheduled auctions should not be bid-able before startTime.
    Auction auction = new Auction(newId, itemId, item.getStartingPrice(), minStep,
        startTime, endTime, AuctionStatus.OPEN);

    manager.addAuction(auction);

    auctionRepository.save(manager.getAllAuctions());
    notifyAuctionUpdated(auction.getId(), "CREATED");
    return new Auction(auction);
  }

  // =========================
  // CLOSE
  // =========================

  @Override
  public void closeAuction(Long auctionId) {
    AuctionValidator.validateId(auctionId);

    Auction auction = manager.getAuction(auctionId);

    AuctionValidator.validateAuctionExists(auction, auctionId);

    auction.close(); //Auction handles everything safely
    auctionRepository.save(manager.getAllAuctions());
  }

  // =========================
  // PAY
  // =========================
  @Override
  public void payAuction(Long auctionId, Long bidderId) {
    AuctionValidator.validateId(auctionId);

    if (bidderId == null) {
      throw new ValidationException(
          "Bidder id cannot be null"
      );
    }

    Auction auction = manager.getAuction(auctionId);

    AuctionValidator.validateAuctionExists(auction, auctionId);

    auction.markAsPaid(bidderId);

    auctionRepository.save(manager.getAllAuctions());
  }

  // =========================
  // GET ALL
  // =========================

  @Override
  public Collection<Auction> getAllAuctions() {
    Collection<Auction> auctions =
        manager.getAllAuctions();

    boolean changed = false;

    for (Auction auction : auctions) {
      AuctionStatus oldStatus =
          auction.getStatus();

      auction.refreshStatus();

      if (oldStatus != auction.getStatus()) {
        changed = true;
        notifyAuctionUpdated(auction.getId(), "STATUS_CHANGED");
        if (auction.getStatus() == AuctionStatus.RUNNING) {
          triggerAutoBids(auction.getId());
        }
      }
    }

    if (changed) {
      auctionRepository.save(auctions);
    }

    return auctions.stream()
        .map(Auction::new)
        .toList();
  }

  // =========================
  // PLACE BID
  // =========================

  @Override
  public void placeBid(Long auctionId, Long userId, double bidPrice) {
    AuctionValidator.validatePlaceBid(auctionId, userId, bidPrice);

    Auction auction = manager.getAuction(auctionId);

    AuctionValidator.validateAuctionExists(auction, auctionId);

    LocalDateTime now = LocalDateTime.now();

    Bid bid = new Bid(null, auctionId, userId, bidPrice, now);

    manager.placeBid(auctionId, bid);

    // Nếu lệnh trên chạy thành công không văng Exception
    System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

    // BUG FIX: Phải save lại xuống cơ sở dữ liệu sau khi quản lý in-memory đã thêm xong
    auctionRepository.save(manager.getAllAuctions());

    notifyObservers(auctionId, userId, bidPrice);

    processAutoBids(auctionId, userId, bidPrice);
  }

  // =========================
  // GET AUCTION
  // =========================

  @Override
  public Auction getAuctionById(Long id) {
    AuctionValidator.validateId(id);

    Auction auction = manager.getAuction(id);

    AuctionValidator.validateAuctionExists(auction, id);

    AuctionStatus oldStatus =
        auction.getStatus();

    auction.refreshStatus();

    // persist if state changed
    if (oldStatus != auction.getStatus()) {
      auctionRepository.save(
          manager.getAllAuctions()
      );
      notifyAuctionUpdated(auction.getId(), "STATUS_CHANGED");
      if (auction.getStatus() == AuctionStatus.RUNNING) {
          triggerAutoBids(auction.getId());
      }
    }

    return new Auction(auction); // defensive copy
  }

  // =========================
  // UPDATE AUCTION
  // =========================

  @Override
  public void updateAuction(Long id, LocalDateTime start, LocalDateTime end) {
    AuctionValidator.validateId(id);

    Auction auction = manager.getAuction(id);

    AuctionValidator.validateAuctionExists(auction, id);

    synchronized (auction) {
      auction.refreshStatus();
      AuctionValidator.validateUpdateAuction(auction, start, end);

      auction.setStartTime(start);
      auction.setEndTime(end);

      auctionRepository.save(manager.getAllAuctions());
      notifyAuctionUpdated(auction.getId(), "UPDATED");
    }
  }

  @Override
  public void updateAuction(Long id, LocalDateTime start, LocalDateTime end, double minStep,
                            Long userId, String role) {
    AuctionValidator.validateId(id);

    Auction auction = manager.getAuction(id);

    AuctionValidator.validateAuctionExists(auction, id);

    synchronized (auction) {
      auction.refreshStatus();
      AuctionValidator.validateUpdateAuction(auction, start, end);
      validateAuctionOwner(auction, userId, role);
      if (minStep <= 0) {
        throw new ValidationException("Minimum step must be greater than 0");
      }

      auction.setStartTime(start);
      auction.setEndTime(end);
      auction.setMinStep(minStep);

      // persist change
      auctionRepository.save(manager.getAllAuctions());
      notifyAuctionUpdated(auction.getId(), "UPDATED");
    }
  }

  @Override
  public void deleteAuction(Long id, Long userId, String role) {
    AuctionValidator.validateId(id);

    Auction auction = manager.getAuction(id);
    AuctionValidator.validateAuctionExists(auction, id);

    synchronized (auction) {
      auction.refreshStatus();
      if (auction.getStatus() != AuctionStatus.OPEN) {
        throw new ValidationException("Cannot delete auction once started");
      }
      validateAuctionOwner(auction, userId, role);
      manager.removeAuction(id);
      auctionRepository.save(manager.getAllAuctions());
      notifyAuctionUpdated(id, "DELETED");
    }
  }

  private void validateAuctionOwner(Auction auction, Long userId, String role) {
    if ("ADMIN".equals(role)) {
      return;
    }
    if (!"SELLER".equals(role)) {
      throw new ValidationException("Unauthorized: seller role required");
    }
    if (itemService == null) {
      throw new ValidationException("Item service is required");
    }
    Item item = itemService.getItemById(auction.getItemId())
        .orElseThrow(() -> new ValidationException("Item not found: " + auction.getItemId()));
    if (userId == null || !userId.equals(item.getOwnerId())) {
      throw new ValidationException("Unauthorized: auction item does not belong to seller");
    }
  }

  @Override
  public void triggerAutoBids(Long auctionId) {
    Auction auction = manager.getAuction(auctionId);
    if (auction == null) {
      return;
    }

    synchronized (auction) {
      auction.refreshStatus();
      if (auction.getStatus() != AuctionStatus.RUNNING) {
        return;
      }
    }

    Bid highestBid = auction.getHighestBid();
    Long lastBidderId = (highestBid != null) ? highestBid.getBidderId() : null;
    double currentPrice = (highestBid != null) ? highestBid.getAmount() : auction.getStartingPrice();

    processAutoBids(auctionId, lastBidderId, currentPrice);
  }

  private void processAutoBids(Long auctionId, Long lastBidderId, double currentPrice) {
    Collection<AutoBid> activeAutoBids = autoBidManager.getAutoBidsForAuction(auctionId);
    Auction auction = manager.getAuction(auctionId);
    if (auction == null || activeAutoBids.isEmpty()) {
      return;
    }

    // Evaluate exhaustion for all active autobids
    java.util.List<AutoBid> exhaustedBids = new java.util.ArrayList<>();
    for (AutoBid autoBid : activeAutoBids) {
      double currentMax;
      double minimumRequiredBid;

      synchronized (auction) {
        currentMax = (auction.getHighestBid() == null)
            ? auction.getStartingPrice() : auction.getHighestBid().getAmount();

        double dynamicIncrement = BidIncrementUtil.calculateIncrement(currentMax);
        double actualStep = Math.max(dynamicIncrement, auction.getMinStep());

        // The first bid must also be currentMax + actualStep according to Auction.addBid logic
        minimumRequiredBid = currentMax + actualStep;
      }

      if (minimumRequiredBid > autoBid.getMaxAmount()) {
        exhaustedBids.add(autoBid);
      }
    }

    // Remove and notify exhausted bids
    for (AutoBid autoBid : exhaustedBids) {
      autoBidManager.removeAutoBid(auctionId, autoBid.getUserId());
      // Always notify so the client resets the UI.
      // The client will distinguish if they are the leader to show an appropriate message.
      Bid highest = auction.getHighestBid();
      boolean isLeader = highest != null && highest.getBidderId().equals(autoBid.getUserId());
      notifyOutbid(auctionId, autoBid.getUserId(), currentPrice, isLeader);
    }

    // Place bid for the first eligible user
    for (AutoBid autoBid : activeAutoBids) {
      if (exhaustedBids.contains(autoBid)) {
          continue;
      }
      if (autoBid.getUserId().equals(lastBidderId)) {
          continue;
      }

      double currentMax;
      double minimumRequiredBid;

      synchronized (auction) {
        currentMax = (auction.getHighestBid() == null)
            ? auction.getStartingPrice() : auction.getHighestBid().getAmount();
        double dynamicIncrement = BidIncrementUtil.calculateIncrement(currentMax);
        double actualStep = Math.max(dynamicIncrement, auction.getMinStep());
        minimumRequiredBid = currentMax + actualStep;
      }

      System.out.println("[Auto-bid] Hệ thống tự động đặt giá " + minimumRequiredBid
          + " cho User " + autoBid.getUserId());
      try {
        placeBid(auctionId, autoBid.getUserId(), minimumRequiredBid);
      } catch (Exception e) {
        System.err.println("[Auto-bid Error] Lỗi khi tự động đặt giá cho User "
            + autoBid.getUserId() + ": " + e.getMessage());
      }
      return; // Only one bid per recursive step
    }
  }}
