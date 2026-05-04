package com.auction.service;

import com.auction.exception.AuctionClosedException;
import com.auction.manager.AuctionManager;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.repository.AuctionRepository;


import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public class AuctionServiceImpl implements AuctionService {
    private final AuctionManager manager = AuctionManager.getInstance();
    private final AuctionRepository auctionRepository;

    // DANH SÁCH OBSERVER (Dùng CopyOnWriteArraySet để an toàn trong Đa luồng)
    private final Set<AuctionObserver> observers = new CopyOnWriteArraySet<>();

    public AuctionServiceImpl(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;

        //LOAD INTO MANAGER (single source of truth)
        if (auctionRepository != null) {
            Map<Long, Auction> loaded = auctionRepository.load();
            if (loaded != null) {
                for (Auction a : loaded.values()){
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

    // =========================
    // CREATE
    // =========================

    @Override
    public void createAuction(Long id, Long itemId, LocalDateTime startTime,
                              LocalDateTime endTime){
        if (id == null || endTime == null || startTime == null) throw new IllegalArgumentException("Invalid Input");

        if (endTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("End time must be in the future");
        }

        if (startTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Start time must be in the future");
        }

        if (startTime.isAfter(endTime)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }

        // Scheduled auctions should not be bid-able before startTime.
        Auction auction = new Auction(id, itemId, startTime, endTime, AuctionStatus.OPEN);

        manager.addAuction(auction);

        auctionRepository.save(manager.getAllAuctions());
    }

    // =========================
    // CLOSE
    // =========================

    @Override
    public void closeAuction(Long auctionId){
        Auction auction = manager.getAuction(auctionId);

        if (auction == null) throw new IllegalArgumentException("Auction not found: " + auctionId);

        auction.close(); //Auction handles everything safely
        auctionRepository.save(manager.getAllAuctions());
    }

    // =========================
    // PAY
    // =========================
    public void payAuction(Long auctionId, Long BidderId) {
        Auction auction = manager.getAuction(auctionId);

        if (auction == null) throw new IllegalArgumentException("Auction not found: " + auctionId);

        auction.markAsPaid(BidderId);

        auctionRepository.save(manager.getAllAuctions());
    }

    // =========================
    // GET ALL
    // =========================

    @Override
    public Collection<Auction> getAllAuctions(){

        boolean changed = false;

        //auto update expired auctions
        for (Auction auction : manager.getAllAuctions()) {
            synchronized (auction) {
                if (auction.getStatus() == AuctionStatus.RUNNING &&
                        LocalDateTime.now().isAfter(auction.getEndTime())) {

                    auction.close();
                    changed = true;
                }
            }
        }

        if (changed) {
            auctionRepository.save(manager.getAllAuctions());
        }

        return manager.getAllAuctions();
    }

    // =========================
    // PLACE BID
    // =========================

    @Override
    public void placeBid(Long auctionId, Long userId, double bidPrice) {
        Auction auction = manager.getAuction(auctionId);

        if (auction == null) {
            throw new IllegalArgumentException("Auction not found");
        }

        LocalDateTime now = LocalDateTime.now();

        Bid bid = new Bid(null, auctionId, userId, bidPrice, now);

        manager.placeBid(auctionId, bid);

        // persist change
        auctionRepository.save(manager.getAllAuctions());

        // Nếu lệnh trên chạy thành công không văng Exception
        System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

        // BUG FIX: Phải save lại xuống cơ sở dữ liệu (CSV) sau khi quản lý in-memory đã thêm xong
        auctionRepository.save(manager.getAllAuctions());

        notifyObservers(auctionId, userId, bidPrice);
    }

    // =========================
    // GET AUCTION
    // =========================

    @Override
    public Auction getAuctionById (Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }

        Auction auction = manager.getAuction(id);

        if (auction == null) {
            throw new IllegalArgumentException("Auction not found");
        }

        return new Auction(auction); // defensive copy
    }

    // =========================
    // UPDATE AUCTION
    // =========================

    @Override
    public void updateAuction(Long id, LocalDateTime start, LocalDateTime end) {
        if (id == null) {
            throw new IllegalArgumentException("id cannot be null");
        }

        Auction auction = manager.getAuction(id);

        if (auction == null) {
            throw new IllegalArgumentException("Auction not found");
        }

        synchronized (auction){
            AuctionStatus status = auction.getStatus();

            if (status != AuctionStatus.OPEN) {
                throw new AuctionClosedException("Cannot update auction once started");
            }

            if (start == null || end == null) {
                throw new IllegalArgumentException("Start/end cannot be null");
            }

            if (end.isBefore(start)) {
                throw new IllegalArgumentException("End time must be after start time");
            }

            auction.setStartTime(start);
            auction.setEndTime(end);

            // persist change
            auctionRepository.save(manager.getAllAuctions());
        }
    }
}
