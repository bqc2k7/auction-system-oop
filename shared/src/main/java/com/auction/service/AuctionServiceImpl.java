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
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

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
        LocalDateTime now = LocalDateTime.now();
        if (startTime.isBefore(now)) {
            throw new IllegalArgumentException("Start time must be in the future");
        }
        if (endTime.isBefore(now)) {
            throw new IllegalArgumentException("End time must be in the future");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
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

            Bid newBid = new Bid(null, auctionId, userId, bidPrice, now);
            auction.addBid(newBid);
            refreshStatus(auction, LocalDateTime.now());
        }

        persistAuctions();
        notifyObservers(auctionId, userId, bidPrice);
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
                throw new AuctionClosedException("Cannot close auction in status: " + status);
            }
            if (status == AuctionStatus.FINISHED) {
                return;
            }
            completeAuction(auction);
        }

        persistAuctions();
    }

    @Override
    public void updateAuction(Auction auction) {
        if (auction == null || auction.getId() == null) {
            throw new IllegalArgumentException("Auction is required");
        }
        if (!auctions.containsKey(auction.getId())) {
            throw new IllegalArgumentException("Auction not found: " + auction.getId());
        }

        auctions.put(auction.getId(), new Auction(auction));
        persistAuctions();
    }

    @Override
    public Optional<Auction> getAuctionById(Long auctionId) {
        if (auctionId == null) {
            return Optional.empty();
        }

        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            return Optional.empty();
        }

        boolean changed;
        synchronized (auction) {
            changed = refreshStatus(auction, LocalDateTime.now());
        }
        if (changed) {
            persistAuctions();
        }

        return Optional.of(new Auction(auction));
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

        return auctions.values().stream()
                .map(Auction::new)
                .collect(Collectors.toCollection(ArrayList::new));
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

    private boolean refreshStatus(Auction auction, LocalDateTime now) {
        if (auction == null || now == null) {
            return false;
        }

        AuctionStatus before = auction.getStatus();
        if (before == AuctionStatus.PAID || before == AuctionStatus.CANCELED || before == AuctionStatus.FINISHED) {
            return false;
        }

        if (!now.isBefore(auction.getEndTime())) {
            completeAuction(auction);
        } else if (before == AuctionStatus.OPEN && !now.isBefore(auction.getStartTime())) {
            auction.setStatus(AuctionStatus.RUNNING);
        }

        return before != auction.getStatus();
    }

    private void completeAuction(Auction auction) {
        Bid winningBid = auction.getBids().stream()
                .max(Comparator.comparingDouble(Bid::getAmount))
                .orElse(null);

        if (winningBid == null) {
            auction.setWinnerId(null);
            auction.setStatus(AuctionStatus.CANCELED);
            return;
        }

        auction.setWinnerId(winningBid.getBidderId());
        auction.setStatus(AuctionStatus.FINISHED);
    }

    private void persistAuctions() {
        if (auctionRepository != null) {
            auctionRepository.save(auctions.values());
        }
    }
}
