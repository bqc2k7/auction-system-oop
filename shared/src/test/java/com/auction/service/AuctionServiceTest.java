package com.auction.service;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.repository.AuctionRepository;
import com.auction.repository.ItemRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuctionServiceTest {

    @Test
    void testPlaceBid_ThrowsAuctionClosedException() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(100L, "Painting", "desc", 100.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction closedAuction = new Auction(
                1L,
                100L,
                LocalDateTime.now().minusDays(2),
                LocalDateTime.now().minusDays(1),
                AuctionStatus.FINISHED,
                99L
        );
        auctionRepo.put(closedAuction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);
        assertThrows(AuctionClosedException.class, () -> auctionService.placeBid(1L, 99L, 500.0));
    }

    @Test
    void testPlaceBid_ThrowsInvalidBidException_WhenPriceTooLow() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(101L, "Statue", "desc", 100.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction runningAuction = new Auction(
                2L,
                101L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        runningAuction.addBid(new Bid(10L, 2L, 88L, 1000.0, LocalDateTime.now()));
        auctionRepo.put(runningAuction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);
        assertThrows(InvalidBidException.class, () -> auctionService.placeBid(2L, 99L, 500.0));
    }

    @Test
    void testPlaceBid_Success() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(102L, "Vase", "desc", 100.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction runningAuction = new Auction(
                3L,
                102L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        runningAuction.addBid(new Bid(11L, 3L, 77L, 500.0, LocalDateTime.now()));
        auctionRepo.put(runningAuction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);
        auctionService.placeBid(3L, 99L, 700.0);

        Auction persisted = auctionRepo.get(3L);
        assertNotNull(persisted);
        assertEquals(2, persisted.getBids().size());
        assertEquals(700.0, persisted.getBids().get(1).getAmount());
    }

    @Test
    void testCreateAuction_Success() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(200L, "Portrait", "desc", 200.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);

        auctionService.createAuction(
                5L,
                200L,
                LocalDateTime.now().plusMinutes(10),
                LocalDateTime.now().plusHours(2)
        );

        assertNotNull(auctionRepo.get(5L));
    }

    @Test
    void testCloseAuction_AssignsWinner() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(201L, "Portrait", "desc", 200.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction auction = new Auction(
                7L,
                201L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        auction.addBid(new Bid(21L, 7L, 1L, 300.0, LocalDateTime.now().minusMinutes(10)));
        auction.addBid(new Bid(22L, 7L, 2L, 500.0, LocalDateTime.now().minusMinutes(5)));
        auctionRepo.put(auction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);
        auctionService.closeAuction(7L);

        Auction persisted = auctionRepo.get(7L);
        assertEquals(AuctionStatus.FINISHED, persisted.getStatus());
        assertEquals(2L, persisted.getWinnerId());
    }

    @Test
    void testCloseAuction_WithoutBids_CancelsAuction() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(202L, "Sketch", "desc", 50.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction auction = new Auction(
                8L,
                202L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        auctionRepo.put(auction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);
        auctionService.closeAuction(8L);

        Auction persisted = auctionRepo.get(8L);
        assertEquals(AuctionStatus.CANCELED, persisted.getStatus());
        assertNull(persisted.getWinnerId());
    }

    @Test
    void testGetAuctionById_ReturnsDefensiveCopy() {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(203L, "Sketch", "desc", 50.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction auction = new Auction(
                9L,
                203L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        auctionRepo.put(auction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);
        Optional<Auction> loaded = auctionService.getAuctionById(9L);

        assertTrue(loaded.isPresent());
        loaded.get().setStatus(AuctionStatus.CANCELED);
        assertEquals(AuctionStatus.RUNNING, auctionRepo.get(9L).getStatus());
    }

    @Test
    void testConcurrentBidding_HighestBidWins() throws Exception {
        InMemoryItemRepository itemRepo = new InMemoryItemRepository();
        itemRepo.put(new Art(300L, "Canvas", "desc", 100.0));

        InMemoryAuctionRepository auctionRepo = new InMemoryAuctionRepository();
        Auction runningAuction = new Auction(
                6L,
                300L,
                LocalDateTime.now().minusMinutes(1),
                LocalDateTime.now().plusMinutes(10),
                AuctionStatus.RUNNING
        );
        runningAuction.addBid(new Bid(12L, 6L, 1L, 1000.0, LocalDateTime.now()));
        auctionRepo.put(runningAuction);

        AuctionServiceImpl auctionService = new AuctionServiceImpl(auctionRepo, itemRepo);

        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        Callable<Boolean> bidder1 = () -> {
            startLatch.await();
            try {
                auctionService.placeBid(6L, 2L, 1100.0);
                return true;
            } catch (InvalidBidException e) {
                return false;
            }
        };

        Callable<Boolean> bidder2 = () -> {
            startLatch.await();
            try {
                auctionService.placeBid(6L, 3L, 1300.0);
                return true;
            } catch (InvalidBidException e) {
                return false;
            }
        };

        Future<Boolean> f1 = executor.submit(bidder1);
        Future<Boolean> f2 = executor.submit(bidder2);
        startLatch.countDown();

        f1.get(3, TimeUnit.SECONDS);
        f2.get(3, TimeUnit.SECONDS);
        executor.shutdownNow();

        Auction persisted = auctionRepo.get(6L);
        List<Bid> bids = persisted.getBids();
        double highest = bids.stream().mapToDouble(Bid::getAmount).max().orElse(0.0);

        assertEquals(1300.0, highest);
        assertTrue(bids.size() >= 2);
    }

    private static class InMemoryAuctionRepository implements AuctionRepository {
        private final Map<Long, Auction> store = new ConcurrentHashMap<>();

        @Override
        public Map<Long, Auction> load() {
            Map<Long, Auction> copy = new HashMap<>();
            for (Map.Entry<Long, Auction> entry : store.entrySet()) {
                copy.put(entry.getKey(), new Auction(entry.getValue()));
            }
            return copy;
        }

        @Override
        public void save(Collection<Auction> auctions) {
            store.clear();
            for (Auction auction : auctions) {
                store.put(auction.getId(), new Auction(auction));
            }
        }

        void put(Auction auction) {
            store.put(auction.getId(), new Auction(auction));
        }

        Auction get(Long id) {
            Auction auction = store.get(id);
            return auction == null ? null : new Auction(auction);
        }
    }

    private static class InMemoryItemRepository implements ItemRepository {
        private final Map<Long, Item> store = new ConcurrentHashMap<>();

        @Override
        public Map<Long, Item> load() {
            return new HashMap<>(store);
        }

        @Override
        public void save(Collection<Item> items) {
            store.clear();
            for (Item item : items) {
                store.put(item.getId(), item);
            }
        }

        void put(Item item) {
            store.put(item.getId(), item);
        }
    }
}
