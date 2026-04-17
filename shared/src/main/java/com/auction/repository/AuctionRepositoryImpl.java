package com.auction.repository;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.util.AppConstant;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class AuctionRepositoryImpl implements AuctionRepository{
    public static final String LỖI_ĐỌC_FILE_BID = "❌ Lỗi đọc file Bid: ";
    private static final String FILE_PATH = AppConstant.AUCTION_FILE;
    private static final String BID_FILE_PATH = AppConstant.BID_FILE;

    // =========================
    // SAVE
    // =========================
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    @Override
    public void save(Collection<Auction> auctions) {
        File file = new File(FILE_PATH);

        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            boolean success = parent.mkdirs();
            if (!success) {
                System.err.println("Could not create directory: " + parent);
            }
        }

        File bid_file = new File(BID_FILE_PATH);

        // Ensure the directory exists
        File bid_parent = bid_file.getParentFile();
        if (bid_parent != null && !bid_parent.exists()) {
            boolean success = bid_parent.mkdirs();
            if (!success) {
                System.err.println("Could not create directory: " + bid_parent);
            }
        }
        try(BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                        new FileOutputStream(file, false), StandardCharsets.UTF_8))) {
            // Inside save()
            try (BufferedWriter bid_writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(bid_file, false), StandardCharsets.UTF_8))) {
                for (Auction auction : auctions) {
                    if (auction == null) continue;

                    writer.write(String.join(",",
                            safe(auction.getId()),
                            safe(auction.getItemId()),
                            time(auction.getStartTime()),
                            time(auction.getEndTime()),
                            safe(auction.getStatus())
                    ));
                    writer.newLine();

                    //Save bid
                    List<Bid> bids = auction.getBids();
                    if (bids == null) continue;
                    for (Bid bid : bids) {
                        String line = String.join(",",
                                safe(bid.getId()),
                                safe(bid.getAuctionId()),
                                safe(bid.getBidderId()),
                                safe(bid.getAmount()),
                                time(bid.getTime())
                        );

                        bid_writer.write(line);
                        bid_writer.newLine();
                    }
                }
            }
            catch (IOException e) {
                System.err.println("❌ Lỗi ghi file Bid: " + e.getMessage());
            }
        }
        catch (IOException e) {
            System.err.println("❌ Lỗi ghi file Auction: " + e.getMessage());
        }
    }
    @Override
    public Map<Long, Auction> load(){
        Map<Long, Auction> auctions = new HashMap<>();
        File file = new File(FILE_PATH);

        if (!file.exists()) return auctions;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)
        )) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                String[] d = line.split(",", -1);
                if (d.length < 5) continue;

                try {
                    Long id = Long.parseLong(d[0]);
                    Long itemId = Long.parseLong(d[1]);
                    LocalDateTime startTime =
                            d[2].isEmpty()
                                    ? null
                                    : LocalDateTime.parse(d[2], formatter);
                    LocalDateTime endTime =
                            d[3].isEmpty()
                                    ? null
                                    : LocalDateTime.parse(d[3], formatter);
                    AuctionStatus status = AuctionStatus.valueOf(d[4]);

                    Auction auction = new Auction(id, itemId, startTime, endTime, status);

                    auctions.put(id, auction);
                }
                catch (Exception e) {
                    System.out.println("⚠️ Bỏ dòng lỗi: " + line);
                }
            }
        }
        catch (IOException e) {
            System.err.println("❌ Lỗi đọc file Auction: " + e.getMessage());
        }

        // Load bids.txt
        File bidFile = new File(BID_FILE_PATH);
        if (!bidFile.exists()) return auctions;

        try (BufferedReader bid_reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(bidFile), StandardCharsets.UTF_8))) {
            String bid_line;
            while ((bid_line = bid_reader.readLine()) != null) {
                String[] b = bid_line.split(",", -1);
                if (b.length < 5) continue;

                try {
                    Long bid_id = Long.parseLong(b[0]);
                    Long auctionId = Long.parseLong(b[1]);
                    Long bidderId = Long.parseLong(b[2]);
                    double amount = Double.parseDouble(b[3]);
                    LocalDateTime bid_time = LocalDateTime.parse(b[4], formatter);
                    Auction target = auctions.get(auctionId);

                    Bid bid = new Bid(bid_id, auctionId, bidderId, amount, bid_time);
                    if (target != null) {
                        target.addBid(bid);
                    } else {
                        System.out.println("⚠️ Warning: Ignoring bid " + bid_id + " because Auction " + auctionId + " doesn't exist.");
                    }
                }
                catch (Exception e) {
                    System.out.println("⚠️ Bỏ dòng lỗi: " + bid_line);
                }
            }
        }
        catch (IOException e) {
            System.err.println(LỖI_ĐỌC_FILE_BID + e.getMessage());
        }

        return auctions;

    }

    // =========================
    // UTIL
    // =========================
    private String time(LocalDateTime t) {
        return t == null ? "" : t.format(formatter);
    }
    private String safe(Object o) {
        return o == null ? "" : o.toString();
    }
}
