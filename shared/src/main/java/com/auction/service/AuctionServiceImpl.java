package com.auction.service;

import com.auction.model.Auction;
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
        observers.add(observer);
    }

    public void removeObserver(AuctionObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(Long auctionId, Long bidderId, double newPrice) {
        for (AuctionObserver observer : observers) {
            observer.onBidPlaced(auctionId, bidderId, newPrice);
        }
    }
    // --------------------------------

    @Override
    public boolean placeBid(Long auctionId, Long userId, double bidPrice) {
        Auction currentAuction = auctionRepository.findById(auctionId);

        if (currentAuction == null) {
            throw new IllegalArgumentException("Phiên đấu giá không tồn tại!");
        }

        // KHÓA ĐA LUỒNG TẠI ĐÂY (Giải quyết Race Condition - Lost Update)
        synchronized (currentAuction) {

            // 1. Tìm giá cao nhất từ lịch sử Bid
            double currentMaxPrice = 0.0;
            List<Bid> historyBids = currentAuction.getBids();

            for (Bid b : historyBids) {
                if (b.getAmount() > currentMaxPrice) {
                    currentMaxPrice = b.getAmount();
                }
            }

            // 2. Kiểm tra logic giá
            if (bidPrice > currentMaxPrice) {

                // Khởi tạo Bid mới đúng chuẩn theo constructor của nhóm
                // ID để null (hoặc xử lý tự tăng sau), truyền đủ auctionId, userId, giá, thời gian
                Bid newBid = new Bid(null, auctionId, userId, bidPrice, LocalDateTime.now());
                currentAuction.addBid(newBid);

                // auctionRepository.save(currentAuction); // Bật lên nếu repo có hàm save

                System.out.println("[Thành công] User " + userId + " đặt giá " + bidPrice + " cho Auction " + auctionId);

                // 3. PHÁT THÔNG BÁO CHO TẤT CẢ UI (OBSERVER PATTERN)
                notifyObservers(auctionId, userId, bidPrice);

                return true;
            } else {
                System.out.println("[Thất bại] Giá " + bidPrice + " quá thấp. Hiện tại: " + currentMaxPrice);
                return false;
            }
        }
    }
}
