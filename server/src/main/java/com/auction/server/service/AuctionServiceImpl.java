package com.auction.server.service;

import com.auction.exception.ValidationException;
import com.auction.server.manager.AuctionManager;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.server.repository.AuctionRepository;


import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import com.auction.server.validator.AuctionValidator;

public class AuctionServiceImpl implements AuctionService {
    private final AuctionManager manager = AuctionManager.getInstance();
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

    private void notifyTargetedAuctionUpdated(Long auctionId, String eventType, Set<Long> userIdsToNotify) {
        for (AuctionObserver observer : observers) {
            Long observerUserId = observer.getUserId();
            if (observerUserId != null && userIdsToNotify.contains(observerUserId)) {
                try {
                    observer.onAuctionUpdated(auctionId, eventType);
                } catch (Exception e) {
                    System.out.println("[Cảnh báo] Lỗi khi gửi thông báo mục tiêu: " + e.getMessage());
                }
            }
        }
    }

    private void notifyTargetedNotification(Set<Long> userIdsToNotify,
                                            String title,
                                            String message,
                                            boolean forceLogout) {
        for (AuctionObserver observer : observers) {
            Long observerUserId = observer.getUserId();
            if (observerUserId != null && userIdsToNotify.contains(observerUserId)) {
                try {
                    observer.onNotification(title, message, forceLogout);
                } catch (Exception e) {
                    System.out.println("[Cảnh báo] Lỗi khi gửi notification mục tiêu: " + e.getMessage());
                }
            }
        }
    }

    // =========================
    // CREATE
    // =========================

    @Override
    public Auction createAuction(Long itemId,
                                 LocalDateTime startTime,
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
            Item item = itemService.getItemById(itemId).orElseThrow(() -> new ValidationException(
                    "Item not found: " + itemId));

            if ("SELLER".equals(creatorRole) && !creatorUserId.equals(item.getOwnerId())) {
                throw new ValidationException("Unauthorized: item does not belong to seller");
            }

            if (manager.getAllAuctions().stream().anyMatch(existingAuction -> itemId.equals(
                    existingAuction.getItemId()))) {
                throw new ValidationException("Item already has an auction");
            }

            long newId = manager.getAllAuctions().stream().map(Auction::getId).filter(
                    existingId -> existingId != null).max(Long::compareTo).orElse(0L) + 1L;

            auction = new Auction(newId,
                    itemId,
                    item.getStartingPrice(),
                    minStep,
                    startTime,
                    endTime,
                    AuctionStatus.OPEN);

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
            throw new ValidationException("Bidder id cannot be null");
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
        Collection<Auction> auctions = manager.getAllAuctions();

        boolean changed = false;

        for (Auction auction : auctions) {
            AuctionStatus oldStatus = auction.getStatus();

            auction.refreshStatus();

            if (oldStatus != auction.getStatus()) {
                changed = true;
                notifyAuctionUpdated(auction.getId(), "STATUS_CHANGED");
            }
        }

        if (changed) {
            auctionRepository.save(auctions);
        }

        return auctions.stream().map(Auction::new).toList();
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
    }

    // =========================
    // GET AUCTION
    // =========================

    @Override
    public Auction getAuctionById(Long id) {
        AuctionValidator.validateId(id);

        Auction auction = manager.getAuction(id);

        AuctionValidator.validateAuctionExists(auction, id);

        AuctionStatus oldStatus = auction.getStatus();

        auction.refreshStatus();

        // persist if state changed
        if (oldStatus != auction.getStatus()) {
            auctionRepository.save(manager.getAllAuctions());
            notifyAuctionUpdated(auction.getId(), "STATUS_CHANGED");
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
    public void updateAuction(Long id,
                              LocalDateTime start,
                              LocalDateTime end,
                              double minStep,
                              Long userId,
                              String role) {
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
            if (auction.getStatus() == AuctionStatus.FINISHED ||
                    auction.getStatus() == AuctionStatus.PAID ||
                    auction.getStatus() == AuctionStatus.CANCELED) {
                throw new ValidationException("Cannot cancel an auction that is already finished or canceled");
            }
            auction.setStatus(AuctionStatus.CANCELED);
            auctionRepository.save(manager.getAllAuctions());
            notifyAuctionUpdated(id, "STATUS_CHANGED");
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
        Item item = itemService.getItemById(auction.getItemId()).orElseThrow(() -> new ValidationException(
                "Item not found: " + auction.getItemId()));
        if (userId == null || !userId.equals(item.getOwnerId())) {
            throw new ValidationException("Unauthorized: auction item does not belong to seller");
        }
    }

    @Override
    public void cancelAuctionsBySeller(Long sellerId) {
        if (itemService == null) {
            return;
        }

        // Find items owned by the seller
        Set<Long> sellerItemIds = itemService.getAllItems().stream().filter(item ->
                sellerId.equals(item.getOwnerId())).map(Item::getId).collect(java.util.stream.Collectors.toSet());

        boolean changed = false;
        for (Auction auction : manager.getAllAuctions()) {
            synchronized (auction) {
                auction.refreshStatus();
                if (sellerItemIds.contains(auction.getItemId())) {
                    AuctionStatus status = auction.getStatus();
                    if (status == AuctionStatus.OPEN || status == AuctionStatus.RUNNING) {
                        auction.setStatus(AuctionStatus.CANCELED);
                        changed = true;

                        if (status == AuctionStatus.RUNNING) {
                            // Notify ONLY users who placed a bid
                            Set<Long> biddersToNotify = auction.getBids().stream().map(Bid::getBidderId).collect(
                                    java.util.stream.Collectors.toSet());

                            notifyTargetedAuctionUpdated(auction.getId(), "STATUS_CHANGED", biddersToNotify);
                            notifyTargetedNotification(biddersToNotify, "Thông báo đấu giá",
                                    "Phiên đấu giá #" +
                                            auction.getId() +
                                            " bạn tham gia đã bị hủy do vi phạm của người bán.", false);
                        }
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
        boolean changed = false;
        for (Auction auction : manager.getAllAuctions()) {
            synchronized (auction) {
                auction.refreshStatus();
                if (auction.getStatus() == AuctionStatus.RUNNING) {
                    Bid highestBefore = auction.getHighestBid();
                    boolean removed = auction.removeBidsByBidder(bidderId);
                    if (removed) {
                        changed = true;
                        Bid highestAfter = auction.getHighestBid();
                        // If highest bid changed because of the removal
                        if ((highestBefore != null && highestAfter == null) ||
                                (highestBefore != null && highestAfter != null &&
                                        highestBefore.getAmount() != highestAfter.getAmount())) {

                            Set<Long> biddersToNotify = auction.getBids().stream().map(Bid::getBidderId).collect(
                                    java.util.stream.Collectors.toSet());

                            notifyTargetedAuctionUpdated(auction.getId(), "STATUS_CHANGED", biddersToNotify);
                            notifyTargetedNotification(
                                    biddersToNotify,
                                    "Thông báo đấu giá",
                                    "Giá cao nhất trong phiên đấu giá #" + auction.getId() +
                                            " đã bị điều chỉnh do xử lý tài khoản vi phạm.", false);
                        }
                    }
                }
            }
        }

        if (changed) {
            auctionRepository.save(manager.getAllAuctions());
        }
    }
}
