package com.auction.server.service;

public interface AuctionObserver {
  /**
   * Hàm này sẽ được gọi (hét lên) mỗi khi có người đặt giá thành công.
   * Các class UI (Giao diện) sẽ implement interface này để tự động cập nhật màn hình.
   */
  void onBidPlaced(Long auctionId, Long bidderId, double newPrice);

  void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader);

  /**
   * Phiên bản mở rộng của onAutoBidOutbid có kèm theo giá tiếp theo và giá tối đa cũ.
   */
  default void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                               double nextBidAmount, double maxAmount, boolean isLeader) {
    // Mặc định gọi hàm cũ có 4 tham số để duy trì tương thích
    onAutoBidOutbid(auctionId, userId, currentPrice, nextBidAmount, isLeader);
  }

  /**
   * Phiên bản mở rộng có kèm theo giá tiếp theo (giữ lại để tương thích với code đang có).
   */
  default void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                               double nextBidAmount, boolean isLeader) {
    onAutoBidOutbid(auctionId, userId, currentPrice, isLeader);
  }

  /**
   * Hàm này sẽ được gọi khi có thay đổi tổng quát trên phiên đấu giá
   * như tạo mới hoặc đổi trạng thái.
   */
  void onAuctionUpdated(Long auctionId, String eventType);

  /**
   * Kiểm tra xem Observer này có đang theo dõi phiên đấu giá này không.
   */
  boolean isWatching(Long auctionId);

  /**
   * Lấy ID của người dùng đang kết nối (để gửi thông báo đích danh).
   */
  Long getUserId();

  /**
   * Gửi thông báo trực tiếp tới client này (kèm cờ ép đăng xuất nếu cần).
   */
  void onNotification(String title, String message, boolean forceLogout);
}
