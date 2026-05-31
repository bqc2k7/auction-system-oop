package com.auction.network.dto;

import com.auction.model.Admin;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DtoSmokeTest {

    @Test
    void requestClassesExposeConstructorValues() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = LocalDateTime.now().plusHours(2);

        CreateItemRequest createItem = new CreateItemRequest("ART", "A", "D", 100.0);
        UpdateItemRequest updateItem = new UpdateItemRequest(1L, "ART", "B", "D2", 200.0);
        CreateAuctionRequest createAuction = new CreateAuctionRequest(2L, start, end, 10.0);
        UpdateAuctionRequest updateAuction = new UpdateAuctionRequest(3L, start, end, 20.0);
        DeleteItemRequest deleteItem = new DeleteItemRequest(4L);
        DeleteAuctionRequest deleteAuction = new DeleteAuctionRequest(5L);
        BanUserRequest banUser = new BanUserRequest(6L, true);
        CancelAuctionRequest cancelAuction = new CancelAuctionRequest(7L);
        LoginRequest login = new LoginRequest("user", "pass");
        RegisterRequest register = new RegisterRequest("u", "p", "e@e.com", "addr", "BIDDER");
        PlaceBidRequest placeBid = new PlaceBidRequest(8L, 300.0);
        WatchAuctionRequest watch = new WatchAuctionRequest(9L);
        GetItemsRequest getItems = new GetItemsRequest();
        GetAuctionsRequest getAuctions = new GetAuctionsRequest();
        GetUsersRequest getUsers = new GetUsersRequest();

        assertEquals("ART", createItem.getType());
        assertEquals(1L, updateItem.getItemId());
        assertEquals(2L, createAuction.getItemId());
        assertEquals(3L, updateAuction.getAuctionId());
        assertEquals(4L, deleteItem.getItemId());
        assertEquals(5L, deleteAuction.getAuctionId());
        assertEquals(6L, banUser.getUserId());
        assertEquals(true, banUser.isBan());
        assertEquals(7L, cancelAuction.getAuctionId());
        assertEquals("user", login.getUsername());
        assertEquals("BIDDER", register.getRole());
        assertEquals(8L, placeBid.getAuctionId());
        assertEquals(9L, watch.getAuctionId());
        assertEquals(GetItemsRequest.class, getItems.getClass());
        assertEquals(GetAuctionsRequest.class, getAuctions.getClass());
        assertEquals(GetUsersRequest.class, getUsers.getClass());
    }

    @Test
    void responseRecordsAndClassesExposeValues() {
        Auction auction = new Auction(9L, 99L, LocalDateTime.now(),
            LocalDateTime.now().plusHours(1), AuctionStatus.OPEN);
        Art item = new Art(10L, "Painting", "Oil", 100.0);
        Admin user = new Admin(1L, "admin", "pw", "a@a.com", "HCM");

        AuctionSummary summary = new AuctionSummary(auction, 1L, "bidder", 120.0,
            Map.of(1L, "bidder"));
        BidUpdateResponse bidUpdate = new BidUpdateResponse(1L, 2L, 150.0);
        AuctionUpdateResponse auctionUpdate = new AuctionUpdateResponse(1L, "CLOSED");
        CreateItemResponse createItemResponse = new CreateItemResponse(item);
        CreateAuctionResponse createAuctionResponse = new CreateAuctionResponse(auction);
        LoginResponse loginResponse = new LoginResponse(user);
        GetItemsResponse getItemsResponse = new GetItemsResponse(List.of(item));
        GetAuctionsResponse getAuctionsResponse = new GetAuctionsResponse(List.of(summary));
        UserSummary userSummary = new UserSummary(1L, "admin", "a@a.com", "ADMIN", true);
        GetUsersResponse getUsersResponse = new GetUsersResponse(List.of(userSummary));
        NotificationResponse notification = new NotificationResponse("title", "message", true);
        SuccessResponse success = new SuccessResponse("ok");
        ErrorResponse error = new ErrorResponse("bad");

        assertEquals(auction, summary.auction());
        assertEquals(1L, summary.highestBidderId());
        assertEquals(150.0, bidUpdate.getNewPrice());
        assertEquals("CLOSED", auctionUpdate.eventType());
        assertEquals(item, createItemResponse.item());
        assertEquals(auction, createAuctionResponse.auction());
        assertEquals(user, loginResponse.user());
        assertEquals(1, getItemsResponse.items().size());
        assertEquals(1, getAuctionsResponse.auctions().size());
        assertEquals(1, getUsersResponse.users().size());
        assertEquals("ADMIN", getUsersResponse.users().get(0).role());
        assertEquals(true, getUsersResponse.users().get(0).banned());
        assertEquals("title", notification.title());
        assertEquals(true, notification.forceLogout());
        assertEquals("ok", success.message());
        assertEquals("bad", error.message());
    }
}
