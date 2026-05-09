package com.auction.server.stub;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.server.service.AuctionObserver;
import com.auction.server.service.AuctionService;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
/**
 * Lớp Stub triển khai AuctionService dành cho mục đích kiểm thử (testing).
 * Lớp này sử dụng ConcurrentHashMap để lưu trữ các phiên đấu giá trên RAM,
 * cho phép kiểm thử độc lập các logic nghiệp vụ của server và giao thức mạng
 * mà không cần phải thiết lập database hay đọc/ghi file (I/O).
 */
public class InMemoryAuctionService implements AuctionService {
    private final Map<Long, Auction> store = new ConcurrentHashMap<>();
    private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>();

    @Override
    public void createAuction(Long id, Long itemId, LocalDateTime startTime, LocalDateTime endTime) {
        Auction auction = new Auction(id, itemId, startTime, endTime, AuctionStatus.OPEN);
        store.put(id, auction);
    }

    @Override
    public void placeBid(Long auctionId, Long userId, double bidPrice) {
        Auction auction = store.get(auctionId);
        if (auction != null) {
            for (AuctionObserver observer : observers) {
                if (observer.isWatching(auctionId)) {
                    observer.onBidPlaced(auctionId, userId, bidPrice);
                }
            }
        }
    }

    @Override
    public void closeAuction(Long auctionId) {
        // Simplified for stub
    }

    @Override
    public void payAuction(Long auctionId, Long bidderId) {
        // Simplified for stub
    }

    @Override
    public Collection<Auction> getAllAuctions() {
        return store.values();
    }

    @Override
    public void addObserver(AuctionObserver observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(AuctionObserver observer) {
        observers.remove(observer);
    }

    @Override
    public Auction getAuctionById(Long id) {
        return store.get(id);
    }

    @Override
    public void updateAuction(Long id, LocalDateTime start, LocalDateTime end) {
        // Simplified for stub
    }
}
