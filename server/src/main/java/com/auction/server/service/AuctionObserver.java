package com.auction.server.service;

public interface AuctionObserver {
  /**
   * Hàm này sẽ được gọi (hét lên) mỗi khi có người đặt giá thành công.
   * Các class UI (Giao diện) sẽ implement interface này để tự động cập nhật màn hình.
   */
  void onBidPlaced(Long auctionId, Long bidderId, double newPrice);

  void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader);

  /**
   * Hàm này sẽ được gọi khi có thay đổi tổng quát trên phiên đấu giá
   * như tạo mới hoặc đổi trạng thái.
   */
  void onAuctionUpdated(Long auctionId, String eventType);

  /**
   * Kiểm tra xem Observer này có đang theo dõi phiên đấu giá này không.
   */
  boolean isWatching(Long auctionId);
}
