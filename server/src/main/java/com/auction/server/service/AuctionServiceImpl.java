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


import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import com.auction.server.validator.AuctionValidator;
import com.auction.util.AppConstant;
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

  private void notifyOutbid(Long auctionId, Long userId, double currentPrice,
                           double nextBidAmount, double maxAmount, boolean isLeader) {
    for (AuctionObserver observer : observers) {
      try {
        observer.onAutoBidOutbid(auctionId, userId, currentPrice, nextBidAmount, maxAmount, isLeader);
      } catch (Exception e) {
        System.out.println("[Cảnh báo] Lỗi khi gửi thông báo outbid: " + e.getMessage());
      }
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

    Auction auction;
    synchronized (manager) {
      Item item = itemService.getItemById(itemId)
          .orElseThrow(() -> new ValidationException("Item not found: " + itemId));

      if ("SELLER".equals(creatorRole) && !creatorUserId.equals(item.getOwnerId())) {
        throw new ValidationException("Unauthorized: item does not belong to seller");
      }

      if (manager.getAllAuctions().stream()
          .anyMatch(existingAuction -> itemId.equals(existingAuction.getItemId()))) {
        throw new ValidationException("Item already has an auction");
      }

      long newId = manager.getAllAuctions().stream()
          .map(Auction::getId)
          .filter(existingId -> existingId != null)
          .max(Long::compareTo)
          .orElse(0L) + 1L;

      auction = new Auction(newId, itemId, item.getStartingPrice(), minStep,
          startTime, endTime, AuctionStatus.OPEN);

      manager.addAuction(auction);
      auctionRepository.save(manager.getAllAuctions());
    }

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

    if (auction.getWinnerId() == null) {
      throw new ValidationException("No winner for this auction");
    }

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
    boolean extended;
    synchronized (auction) {
      extended = antiSniping(auction, now);
    }

    // Nếu lệnh trên chạy thành công không văng Exception
    System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

    // BUG FIX: Phải save lại xuống cơ sở dữ liệu sau khi quản lý in-memory đã thêm xong
    auctionRepository.save(manager.getAllAuctions());

    if (extended) {
      notifyAuctionUpdated(
          auction.getId(),
          "ANTI_SNIPING_EXTENDED"
      );
    }

    notifyObservers(auctionId, userId, bidPrice);

    processAutoBids(auctionId, userId, bidPrice);
  }

  // =========================
  // ANTI_SNIPING
  // =========================
  public boolean antiSniping(Auction auction, LocalDateTime now){
    Duration remaining = Duration.between(
        now,
        auction.getEndTime()
    );

    if (!remaining.isNegative()
        && remaining.getSeconds()
        <= AppConstant.ANTI_SNIPING_THRESHOLD_SECONDS) {

      auction.setEndTime(
          auction.getEndTime()
              .plusSeconds(AppConstant.ANTI_SNIPING_EXTENSION_SECONDS)
      );

      return true;
    }

    return false;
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
  public void cancelAuction(Long id, Long userId, String role) {
    AuctionValidator.validateId(id);

    Auction auction = manager.getAuction(id);
    AuctionValidator.validateAuctionExists(auction, id);

    synchronized (auction) {
      auction.refreshStatus();
      if (!"ADMIN".equals(role)) {
        throw new ValidationException("Only ADMIN can cancel an auction");
      }
      if (auction.getStatus() == AuctionStatus.FINISHED
          || auction.getStatus() == AuctionStatus.PAID
          || auction.getStatus() == AuctionStatus.CANCELED) {
        throw new ValidationException("Cannot cancel an auction that is already finished or canceled");
      }
      auction.setStatus(AuctionStatus.CANCELED);
      auctionRepository.save(manager.getAllAuctions());
      notifyAuctionUpdated(id, "STATUS_CHANGED");
    }
  }

  @Override
  public void cancelAuctionsBySeller(Long sellerId) {
    if (itemService == null || sellerId == null) {
      return;
    }

    Set<Long> sellerItemIds = itemService.getAllItems().stream()
        .filter(item -> sellerId.equals(item.getOwnerId()))
        .map(Item::getId)
        .collect(java.util.stream.Collectors.toSet());

    boolean changed = false;
    for (Auction auction : manager.getAllAuctions()) {
      synchronized (auction) {
        auction.refreshStatus();
        if (sellerItemIds.contains(auction.getItemId())) {
          AuctionStatus status = auction.getStatus();
          if (status == AuctionStatus.OPEN || status == AuctionStatus.RUNNING) {
            auction.setStatus(AuctionStatus.CANCELED);
            changed = true;
          }
        }
      }
    }

    if (changed) {
      auctionRepository.save(manager.getAllAuctions());
    }
  }

  @Override
  public void removeBidsByBidder(Long bidderId) {
    if (bidderId == null) {
      throw new ValidationException("Bidder id cannot be null");
    }
    boolean changed = false;
    for (Auction auction : manager.getAllAuctions()) {
      synchronized (auction) {
        auction.refreshStatus();
        if (auction.getStatus() == AuctionStatus.RUNNING) {
          boolean removed = auction.removeBidsByBidder(bidderId);
          if (removed) {
            changed = true;
            notifyAuctionUpdated(auction.getId(), "STATUS_CHANGED");
          }
        }
      }
    }

    if (changed) {
      auctionRepository.save(manager.getAllAuctions());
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
    Auction auction = manager.getAuction(auctionId);
    if (auction == null) {
      return;
    }

    java.util.Map<Long, Double> exhaustedUserMaxAmounts = new java.util.HashMap<>();
    boolean warContinues = true;

    while (warContinues) {
      warContinues = performAutoBidIteration(auction, exhaustedUserMaxAmounts);
    }

    notifyExhaustedUsers(auction, exhaustedUserMaxAmounts);
  }

  private boolean performAutoBidIteration(Auction auction, java.util.Map<Long, Double> exhaustedUserMaxAmounts) {
    Collection<AutoBid> activeAutoBids = autoBidManager.getAutoBidsForAuction(auction.getId());
    if (activeAutoBids.isEmpty()) {
      return false;
    }

    double minimumRequiredBid;
    Long currentLeaderId;

    synchronized (auction) {
      Bid highest = auction.getHighestBid();
      double currentMax = (highest == null) ? auction.getStartingPrice() : highest.getAmount();
      currentLeaderId = (highest == null) ? null : highest.getBidderId();

      double dynamicIncrement = BidIncrementUtil.calculateIncrement(currentMax);
      double actualStep = Math.max(dynamicIncrement, auction.getMinStep());
      minimumRequiredBid = currentMax + actualStep;
    }

    // Check for newly exhausted bids
    for (AutoBid autoBid : activeAutoBids) {
      if (minimumRequiredBid > autoBid.getMaxAmount()) {
        autoBidManager.removeAutoBid(auction.getId(), autoBid.getUserId());
        exhaustedUserMaxAmounts.put(autoBid.getUserId(), autoBid.getMaxAmount());
      }
    }

    // Re-fetch active bids after removal and find next bidder
    activeAutoBids = autoBidManager.getAutoBidsForAuction(auction.getId());
    for (AutoBid autoBid : activeAutoBids) {
      if (!autoBid.getUserId().equals(currentLeaderId)) {
        placeAutoBid(auction, autoBid, minimumRequiredBid);
        return true; // A bid was placed, war continues
      }
    }
    return false;
  }

  private void placeAutoBid(Auction auction, AutoBid autoBid, double amount) {
    try {
      LocalDateTime now = LocalDateTime.now();
      Bid nextBid = new Bid(null, auction.getId(), autoBid.getUserId(), amount, now);
      manager.placeBid(auction.getId(), nextBid);

      boolean extended;

      synchronized (auction) {
        extended = antiSniping(auction, now);
      }

      auctionRepository.save(manager.getAllAuctions());

      if (extended) {
        notifyAuctionUpdated(
            auction.getId(),
            "ANTI_SNIPING_EXTENDED"
        );
      }

      notifyObservers(auction.getId(), autoBid.getUserId(), amount);
      System.out.println("[Auto-bid War] Hệ thống đặt giá " + amount + " cho User " + autoBid.getUserId());
    } catch (Exception e) {
      System.err.println("[Auto-bid Error] " + e.getMessage());
    }
  }

  private void notifyExhaustedUsers(Auction auction, java.util.Map<Long, Double> exhaustedUserMaxAmounts) {
    double finalPrice;
    double finalNextBid;
    synchronized (auction) {
      Bid highest = auction.getHighestBid();
      finalPrice = (highest == null) ? auction.getStartingPrice() : highest.getAmount();
      double dynamicIncrement = BidIncrementUtil.calculateIncrement(finalPrice);
      double actualStep = Math.max(dynamicIncrement, auction.getMinStep());
      finalNextBid = finalPrice + actualStep;
    }

    for (java.util.Map.Entry<Long, Double> entry : exhaustedUserMaxAmounts.entrySet()) {
      Long userId = entry.getKey();
      Double maxAmount = entry.getValue();
      Bid highest = auction.getHighestBid();
      boolean isLeader = highest != null && highest.getBidderId().equals(userId);
      notifyOutbid(auction.getId(), userId, finalPrice, finalNextBid, maxAmount, isLeader);
    }
  }
}
