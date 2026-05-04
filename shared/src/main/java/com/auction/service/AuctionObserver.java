package com.auction.service;

public interface AuctionObserver {
    /**
     * Hàm này sẽ được gọi (hét lên) mỗi khi có người đặt giá thành công.
     * Các class UI (Giao diện) sẽ implement interface này để tự động cập nhật màn hình.
     */
    void onBidPlaced(Long auctionId, Long bidderId, double newPrice);
}
