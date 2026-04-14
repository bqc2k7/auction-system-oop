package com.auction.service;

import com.auction.manager.AuctionManager;
import com.auction.model.Bid;
import com.auction.repository.AuctionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class AuctionServiceImpl implements AuctionService {
//    manager.addBid(auctionId, newBid);
//    repository.save(...);

    private final AuctionRepository auctionRepository;

    // DANH SÁCH OBSERVER (Dùng CopyOnWriteArrayList để an toàn trong Đa luồng)
    private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>();

    public AuctionServiceImpl(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
    }

    // --- CÁC HÀM QUẢN LÝ OBSERVER ---
    public void addObserver(AuctionObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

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
    public boolean placeBid(Long auctionId, Long userId, double bidPrice) {
        // Gọi Singleton Manager
        AuctionManager manager = AuctionManager.getInstance();

        // Tạo Bid mới
        Bid newBid = new Bid(null, auctionId, userId, bidPrice, LocalDateTime.now());

        // Nhờ Manager xử lý Đa luồng và Kiểm tra giá hộ
        boolean isSuccess = manager.placeBid(auctionId, newBid);

        if (isSuccess) {
            System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

            notifyObservers(auctionId, userId, bidPrice);
            return true;
        } else {
            System.out.println("[Thất bại] Đặt giá không hợp lệ cho Auction " + auctionId);
            return false;
        }
    }
}
