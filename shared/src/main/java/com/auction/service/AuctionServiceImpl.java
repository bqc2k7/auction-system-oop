package com.auction.service;

import com.auction.exception.AuctionClosedException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.repository.AuctionRepository;
import com.auction.repository.ItemRepository;
import com.auction.repository.ItemRepositoryImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public class AuctionServiceImpl implements AuctionService {
    private final Map<Long, Auction> auctions = new ConcurrentHashMap<>();
    private final AuctionRepository auctionRepository;
    private final ItemRepository itemRepository;
    private final Set<AuctionObserver> observers = new CopyOnWriteArraySet<>();

    public AuctionServiceImpl(AuctionRepository auctionRepository) {
        this(auctionRepository, new ItemRepositoryImpl());
    }

    public AuctionServiceImpl(AuctionRepository auctionRepository, ItemRepository itemRepository) {
        this.auctionRepository = auctionRepository;
        this.itemRepository = itemRepository;
        if (auctionRepository != null) {
            Map<Long, Auction> loaded = auctionRepository.load();
            if (loaded != null) {
                auctions.putAll(loaded);
            }
        }
    }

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
            try {
                observer.onBidPlaced(auctionId, bidderId, newPrice);
            } catch (Exception e) {
                System.out.println("[Warning] Observer notification failed: " + e.getMessage());
            }
        }
    }

    @Override
    public void createAuction(Long id, Long itemId, LocalDateTime startTime, LocalDateTime endTime) {
        if (id == null) {
            throw new IllegalArgumentException("Auction id is required");
        }
        if (itemId == null) {
            throw new IllegalArgumentException("Item id is required");
        }
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Start time and end time must exist");
        }
        if (startTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Start time must be in the future");
        }
        if (endTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("End time must be in the future");
        }
        if (startTime.isAfter(endTime)) {
            throw new IllegalArgumentException("Start time must be before end time");
        }
        if (auctions.containsKey(id)) {
            throw new IllegalArgumentException("Auction already exists");
        }
        if (itemRepository == null || !itemRepository.load().containsKey(itemId)) {
            throw new IllegalArgumentException("Item not found: " + itemId);
        }

        Auction auction = new Auction(id, itemId, startTime, endTime, AuctionStatus.OPEN);
        Auction existing = auctions.putIfAbsent(id, auction);
        if (existing != null) {
            throw new IllegalStateException("Auction already exists");
        }

        persistAuctions();
    }

    @Override
    public void closeAuction(Long auctionId) {
        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            throw new IllegalArgumentException("Auction not found: " + auctionId);
        }

        synchronized (auction) {
            refreshStatus(auction, LocalDateTime.now());
            AuctionStatus status = auction.getStatus();
            if (status == AuctionStatus.PAID || status == AuctionStatus.CANCELED) {
                throw new IllegalStateException("Cannot close auction in status: " + status);
            }
            if (status == AuctionStatus.FINISHED) {
                return;
            }
            auction.setStatus(AuctionStatus.FINISHED);
        }

        persistAuctions();
    }

    @Override
    public Collection<Auction> getAllAuctions() {
        boolean changed = false;
        LocalDateTime now = LocalDateTime.now();

        for (Auction auction : auctions.values()) {
            synchronized (auction) {
                if (refreshStatus(auction, now)) {
                    changed = true;
                }
            }
        }

        if (changed) {
            persistAuctions();
        }

        return new ArrayList<>(auctions.values());
    }

    @Override
    public void placeBid(Long auctionId, Long userId, double bidPrice) {
        if (auctionId == null || userId == null) {
            throw new IllegalArgumentException("Auction id and user id are required");
        }

        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            throw new IllegalArgumentException("Auction not found");
        }

        synchronized (auction) {
            LocalDateTime now = LocalDateTime.now();
            refreshStatus(auction, now);

            if (auction.getStatus() != AuctionStatus.RUNNING) {
                throw new AuctionClosedException("Auction not running");
            }
            if (!now.isBefore(auction.getEndTime())) {
                auction.setStatus(AuctionStatus.FINISHED);
                throw new AuctionClosedException("Auction expired");
            }

            Bid newBid = new Bid(null, auctionId, userId, bidPrice, now);
            auction.addBid(newBid);
            refreshStatus(auction, LocalDateTime.now());
        }

        persistAuctions();
        notifyObservers(auctionId, userId, bidPrice);
    }

    private boolean refreshStatus(Auction auction, LocalDateTime now) {
        if (auction == null || now == null) {
            return false;
        }

        AuctionStatus before = auction.getStatus();
        if (before == AuctionStatus.PAID || before == AuctionStatus.CANCELED || before == AuctionStatus.FINISHED) {
            return false;
        }

        if (!now.isBefore(auction.getEndTime())) {
            auction.setStatus(AuctionStatus.FINISHED);
        } else if (before == AuctionStatus.OPEN && !now.isBefore(auction.getStartTime())) {
            auction.setStatus(AuctionStatus.RUNNING);
        }

        return before != auction.getStatus();
    }

    private void persistAuctions() {
        if (auctionRepository != null) {
            auctionRepository.save(auctions.values());
        }
    }
}
