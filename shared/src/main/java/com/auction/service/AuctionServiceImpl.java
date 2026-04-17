package com.auction.service;

import com.auction.manager.AuctionManager;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.repository.AuctionRepository;


import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public class AuctionServiceImpl implements AuctionService {
//    manager.addBid(auctionId, newBid);
//    repository.save(...);
    private final Map<Long, Auction> auctions = new ConcurrentHashMap<>();
    private final AuctionRepository auctionRepository;

    // DANH SÁCH OBSERVER (Dùng CopyOnWriteArraySet để an toàn trong Đa luồng)
    private final Set<AuctionObserver> observers = new CopyOnWriteArraySet<>();

    public AuctionServiceImpl(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
        if (auctionRepository != null) {
            Map<Long, Auction> loaded = auctionRepository.load();
            if (loaded != null) {
                this.auctions.putAll(loaded);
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
            try{
            observer.onBidPlaced(auctionId, bidderId, newPrice);
            } catch (Exception e){
                System.out.println("[Cảnh báo] Lỗi khi gửi thông báo cho Observer: " + e.getMessage());
            }
        }
    }
    // --------------------------------

    @Override
    public void createAuction(Long id, Long itemId, LocalDateTime startTime,
                              LocalDateTime endTime){
        if (endTime == null || startTime == null) throw new IllegalArgumentException("Start time and end time must exist");

        if (endTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("End time must be in the future");
        }

        if (startTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Start time must be in the future");
        }

        if (auctions.containsKey(id)) {
            throw new IllegalArgumentException("Auction already exists");
        }

        if (startTime.isAfter(endTime)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }

        // Scheduled auctions should not be bid-able before startTime.
        Auction auction = new Auction(id, itemId, startTime, endTime, AuctionStatus.OPEN);

        Auction existing = auctions.putIfAbsent(id, auction);
        if (existing != null) {
            throw new IllegalStateException("Auction already exists");
        }
        auctionRepository.save(auctions.values());
    }

    @Override
    public void closeAuction(Long auctionId){
        Auction auction = auctions.get(auctionId);

        if (auction == null) throw new IllegalArgumentException("Auction not found: " + auctionId);

        if (auction.getStatus() == AuctionStatus.FINISHED) return;

        auction.setStatus(AuctionStatus.FINISHED);

        auctionRepository.save(auctions.values());
    }

    @Override
    public Collection<Auction> getAllAuctions(){

        boolean changed = false;

        //auto update expired auctions
        for (Auction auction : auctions.values()) {
            if (auction.getStatus() == AuctionStatus.RUNNING &&
                    LocalDateTime.now().isAfter(auction.getEndTime())) {

                auction.setStatus(AuctionStatus.FINISHED);
                changed = true;
            }
        }

        if (changed) {
            auctionRepository.save(auctions.values());
        }

        return auctions.values();
    }

    @Override
    public void placeBid(Long auctionId, Long userId, double bidPrice) {
        //Check expired auction
        Auction auction = auctions.get(auctionId);

        if (auction == null) {
            throw new IllegalArgumentException("Auction not found");
        }

        //Change state if necessary
        if (LocalDateTime.now().isAfter(auction.getStartTime())){
            auction.setStatus(AuctionStatus.RUNNING);
        }

        if (auction.getStatus() != AuctionStatus.RUNNING) {
            throw new IllegalStateException("Auction not running");
        }

        if (LocalDateTime.now().isAfter(auction.getEndTime())) {
            closeAuction(auctionId);
            throw new IllegalStateException("Auction expired");
        }

        // Gọi Singleton Manager
        AuctionManager manager = AuctionManager.getInstance();

        // Tạo Bid mới
        Bid newBid = new Bid(null, auctionId, userId, bidPrice, LocalDateTime.now());


        // Nhờ Manager xử lý Đa luồng và Kiểm tra giá hộ (Sẽ văng Exception nếu sai)
        manager.placeBid(auctionId, newBid);

        // persist change
        auctionRepository.save(auctions.values());

        // Nếu lệnh trên chạy thành công không văng Exception
        System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

        // BUG FIX: Phải save lại xuống cơ sở dữ liệu (CSV) sau khi quản lý in-memory đã thêm xong
        auctionRepository.save(manager.getAllAuctions());

        notifyObservers(auctionId, userId, bidPrice);
    }
}
