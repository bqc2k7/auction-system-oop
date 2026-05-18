package com.auction.server.manager;

import com.auction.exception.ValidationException;
import com.auction.model.AutoBid;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public class AutoBidManager {

    private static volatile AutoBidManager instance;

    private final Map<Long, Map<Long, AutoBid>> autoBids = new ConcurrentHashMap<>();

    private AutoBidManager() {}

    public static AutoBidManager getInstance() {
        if (instance == null) {
            synchronized (AutoBidManager.class) {
                if (instance == null) {
                    instance = new AutoBidManager();
                }
            }
        }
        return instance;
    }

    public void addAutoBids(AutoBid autoBid) {
        if (autoBid == null) {
            throw new ValidationException("Auto-Bid cannot be null");
        }
        if (autoBid.getAuctionId() == null || autoBid.getUserId() == null) {
            throw new ValidationException("Invalid ID");
        }

        autoBids.computeIfAbsent(autoBid.getAuctionId(), k -> new ConcurrentHashMap<>())
                .put(autoBid.getUserId(), autoBid);
    }

    public Collection<AutoBid> getAutoBidsForAuction(Long auctionId) {
        Map<Long, AutoBid> auctionBids = autoBids.get(auctionId);
        if (auctionBids != null) {
            return auctionBids.values();
        }
        return Collections.emptyList();
    }

    public void removeAutoBid(Long auctionId, Long userId) {
        Map<Long, AutoBid> auctionBids = autoBids.get(auctionId);
        if (auctionBids != null) {
            auctionBids.remove(userId);
        }
    }

    public void reset() {
        autoBids.clear();
    }
}
