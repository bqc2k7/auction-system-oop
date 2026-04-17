package com.auction.service;

import com.auction.manager.AuctionManager;
import com.auction.model.Bid;
import com.auction.repository.AuctionRepository;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public class AuctionServiceImpl implements AuctionService {
//    manager.addBid(auctionId, newBid);
//    repository.save(...);

    private final AuctionRepository auctionRepository;

    // DANH SÁCH OBSERVER (Dùng CopyOnWriteArraySet để an toàn trong Đa luồng)
    private final Set<AuctionObserver> observers = new CopyOnWriteArraySet<>();

    public AuctionServiceImpl(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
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
    public void placeBid(Long auctionId, Long userId, double bidPrice) {
        // Gọi Singleton Manager
        AuctionManager manager = AuctionManager.getInstance();

        // Tạo Bid mới
        Bid newBid = new Bid(null, auctionId, userId, bidPrice, LocalDateTime.now());

        // Nhờ Manager xử lý Đa luồng và Kiểm tra giá hộ (Sẽ văng Exception nếu sai)
        manager.placeBid(auctionId, newBid);

        // Nếu lệnh trên chạy thành công không văng Exception
        System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

        // BUG FIX: Phải save lại xuống cơ sở dữ liệu (CSV) sau khi quản lý in-memory đã thêm xong
        auctionRepository.save(manager.getAllAuctions());

        notifyObservers(auctionId, userId, bidPrice);
    }
}
