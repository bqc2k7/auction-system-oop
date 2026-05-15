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

  private void notifyOutbid(Long auctionId, Long userId, double currentPrice) {
    for (AuctionObserver observer : observers) {
      observer.onAutoBidOutbid(auctionId, userId, currentPrice);
    }
  }
  // =========================
  // CREATE
  // =========================

  @Override
  public Auction createAuction(Long itemId, LocalDateTime startTime,
                               LocalDateTime endTime,
                               double minStep) {
    if (itemService == null) {
      throw new ValidationException("Item service is required");
    }

    boolean itemExists = itemService.getItemById(itemId).isPresent();

    AuctionValidator.validateCreateAuction(itemId, itemExists, startTime, endTime);
    if (minStep <= 0) {
      throw new ValidationException("Minimum step must be greater than 0");
    }

    Item item = itemService.getItemById(itemId)
        .orElseThrow(() -> new ValidationException("Item not found: " + itemId));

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
      AuctionValidator.validateUpdateAuction(auction, start, end);

      auction.setStartTime(start);
      auction.setEndTime(end);

      // persist change
      auctionRepository.save(manager.getAllAuctions());
    }
  }

  private void processAutoBids(Long auctionId, Long lastBidderId, double currentPrice) {
    Collection<AutoBid> activeAutoBids = autoBidManager.getAutoBidsForAuction(auctionId);

    for (AutoBid autoBid : activeAutoBids) {
      if (autoBid.getUserId().equals(lastBidderId)) {
          continue;
      }

      double increment = BidIncrementUtil.calculateIncrement(currentPrice);
      double nextBid = currentPrice + increment;

      if (nextBid <= autoBid.getMaxAmount()) {
        System.out.println("[Auto-bid] Hệ thống tự động đặt giá " + nextBid + " cho User " + autoBid.getUserId());

        placeBid(auctionId, autoBid.getUserId(), nextBid);
        return;
      } else {
        notifyOutbid(auctionId, autoBid.getUserId(), currentPrice);
      }
    }
  }
}
