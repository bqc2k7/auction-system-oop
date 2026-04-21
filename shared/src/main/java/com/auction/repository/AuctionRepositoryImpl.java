package com.auction.repository;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.util.AppConstant;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuctionRepositoryImpl implements AuctionRepository {
    private static final String FILE_PATH = AppConstant.AUCTION_FILE;
    private static final String BID_FILE_PATH = AppConstant.BID_FILE;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void save(Collection<Auction> auctions) {
        File auctionFile = new File(FILE_PATH);
        ensureParentDirectory(auctionFile);

        File bidFile = new File(BID_FILE_PATH);
        ensureParentDirectory(bidFile);

        try (BufferedWriter auctionWriter = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(auctionFile, false), StandardCharsets.UTF_8));
             BufferedWriter bidWriter = new BufferedWriter(
                     new OutputStreamWriter(new FileOutputStream(bidFile, false), StandardCharsets.UTF_8))) {

            for (Auction auction : auctions) {
                if (auction == null) {
                    continue;
                }

                auctionWriter.write(String.join(",",
                        safe(auction.getId()),
                        safe(auction.getItemId()),
                        time(auction.getStartTime()),
                        time(auction.getEndTime()),
                        safe(auction.getStatus()),
                        safe(auction.getWinnerId())
                ));
                auctionWriter.newLine();

                List<Bid> bids = auction.getBids();
                for (Bid bid : bids) {
                    bidWriter.write(String.join(",",
                            safe(bid.getId()),
                            safe(bid.getAuctionId()),
                            safe(bid.getBidderId()),
                            safe(bid.getAmount()),
                            time(bid.getTime())
                    ));
                    bidWriter.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("Error saving auctions: " + e.getMessage());
        }
    }

    @Override
    public Map<Long, Auction> load() {
        Map<Long, Auction> auctions = new HashMap<>();
        loadAuctions(auctions);
        loadBids(auctions);
        return auctions;
    }

    private void loadAuctions(Map<Long, Auction> auctions) {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                String[] data = line.split(",", -1);
                if (data.length < 5) {
                    continue;
                }

                try {
                    Long id = Long.parseLong(data[0]);
                    Long itemId = Long.parseLong(data[1]);
                    LocalDateTime startTime = data[2].isEmpty() ? null : LocalDateTime.parse(data[2], FORMATTER);
                    LocalDateTime endTime = data[3].isEmpty() ? null : LocalDateTime.parse(data[3], FORMATTER);
                    AuctionStatus status = AuctionStatus.valueOf(data[4]);
                    Long winnerId = data.length >= 6 && !data[5].isEmpty() ? Long.parseLong(data[5]) : null;

                    auctions.put(id, new Auction(id, itemId, startTime, endTime, status, winnerId));
                } catch (Exception e) {
                    System.out.println("Skipping invalid auction line: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading auctions: " + e.getMessage());
        }
    }

    private void loadBids(Map<Long, Auction> auctions) {
        File bidFile = new File(BID_FILE_PATH);
        if (!bidFile.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(bidFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                String[] data = line.split(",", -1);
                if (data.length < 5) {
                    continue;
                }

                try {
                    Long bidId = data[0].isEmpty() ? null : Long.parseLong(data[0]);
                    Long auctionId = Long.parseLong(data[1]);
                    Long bidderId = Long.parseLong(data[2]);
                    double amount = Double.parseDouble(data[3]);
                    LocalDateTime bidTime = LocalDateTime.parse(data[4], FORMATTER);

                    Auction auction = auctions.get(auctionId);
                    if (auction != null) {
                        auction.addBidDirect(new Bid(bidId, auctionId, bidderId, amount, bidTime));
                    }
                } catch (Exception e) {
                    System.out.println("Skipping invalid bid line: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading bids: " + e.getMessage());
        }
    }

    private void ensureParentDirectory(File file) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            System.err.println("Could not create directory: " + parent);
        }
    }

    private String time(LocalDateTime time) {
        return time == null ? "" : time.format(FORMATTER);
    }

    private String safe(Object value) {
        return value == null ? "" : value.toString();
    }
}
