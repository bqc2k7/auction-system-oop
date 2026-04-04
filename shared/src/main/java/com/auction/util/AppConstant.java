package com.auction.util;

public final class AppConstant {

    // ================= FILE PATH =================
    public static final String USER_FILE = "shared/data/users.csv";
    public static final String ITEM_FILE = "shared/data/items.csv";
    public static final String AUCTION_FILE = "shared/data/auctions.csv";
    public static final String BID_FILE = "shared/data/bids.csv";

    // ================= VALIDATION =================
    public static final int USERNAME_MIN_LENGTH = 3;
    public static final int PASSWORD_MIN_LENGTH = 6;

    public static final double MIN_PRICE = 0.0;
    public static final double MIN_BID_AMOUNT = 0.0;

    // ================= ERROR MESSAGE =================
    public static final String ERR_USER_NULL = "User không hợp lệ";
    public static final String ERR_USERNAME_EMPTY = "Username rỗng";
    public static final String ERR_PASSWORD_INVALID = "Password không hợp lệ";
    public static final String ERR_EMAIL_INVALID = "Email không hợp lệ";

    public static final String ERR_ITEM_NULL = "Item không hợp lệ";
    public static final String ERR_ITEM_NAME_EMPTY = "Tên sản phẩm rỗng";
    public static final String ERR_ITEM_PRICE_INVALID = "Giá không hợp lệ";

    public static final String ERR_BID_NULL = "Bid không hợp lệ";
    public static final String ERR_BID_AMOUNT_INVALID = "Số tiền bid không hợp lệ";

    public static final String ERR_AUCTION_NULL = "Auction không hợp lệ";
    public static final String ERR_AUCTION_TIME_INVALID = "Thời gian auction không hợp lệ";

    // ================= STATUS =================
    public static final boolean AUCTION_ACTIVE = true;
    public static final boolean AUCTION_INACTIVE = false;

    // ================= PRIVATE CONSTRUCTOR =================
    private AppConstant() {
        // tránh tạo object
    }
}