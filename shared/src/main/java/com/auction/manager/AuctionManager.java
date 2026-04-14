package com.auction.manager;

import com.auction.model.Auction;
import com.auction.model.Bid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class AuctionManager {

    private static volatile AuctionManager instance;

    private final Map<Long, Auction> activeAuctions;

    private AuctionManager() {
        this.activeAuctions = new ConcurrentHashMap<>();
    }

    public static AuctionManager getInstance() {
        if (instance == null) {
            synchronized (AuctionManager.class) {
                if (instance == null) {
                    instance = new AuctionManager();
                }
            }
        }
        return instance;
    }

    public void addAuction(Auction auction) {
        if (auction != null && auction.getId() != null) {
            activeAuctions.put(auction.getId(), new Auction(auction)); // defensive
        }
    }

    public List<Auction> getAllAuctions() {
        List<Auction> list = new ArrayList<>();
        for (Auction a : activeAuctions.values()) {
            list.add(new Auction(a)); // defensive copy
        }
        return list;
    }

    public Optional<Auction> getAuctionById(Long id) {
        if (id == null) return Optional.empty();
        Auction a = activeAuctions.get(id);
        return a == null ? Optional.empty() : Optional.of(new Auction(a));
    }

    public void removeAuction(Long id) {
        if (id != null) {
            activeAuctions.remove(id);
        }
    }
    public boolean placeBid(Long auctionId, Bid bid) {
        if (auctionId == null || bid == null || bid.getAuctionId() == null || !auctionId.equals(bid.getAuctionId())) return false;

        Auction auction = activeAuctions.get(auctionId);

        if (auction != null) {
            // Khóa đối tượng thật lại
            synchronized (auction) {

                // 1. Tìm giá lớn nhất hiện tại
                double currentMaxPrice = 0.0;
                List<Bid> currentBids = auction.getBids();

                if(!currentBids.isEmpty()) {
                    // Lấy giá của phần tử cuối cùng trong danh sách
                    for (Bid existingBid : currentBids) {
                        if (existingBid.getAmount() > currentMaxPrice) {
                            currentMaxPrice = existingBid.getAmount();
                        }
                    }
                }

                // 2. Kiểm tra giá và thêm Bid NẾU hợp lệ
                if (bid.getAmount() > currentMaxPrice) {
                    auction.addBid(bid);
                    return true; // Đặt thành công
                }
            }
        }
        return false; // Thất bại (giá thấp hoặc auction không tồn tại)
    }
}
