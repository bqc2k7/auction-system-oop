package com.auction.client.flow.seller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.model.Art;
import com.auction.model.Vehicle;
import com.auction.network.dto.UpdateItemRequest;

import com.auction.model.Electronics;
import com.auction.model.Item;
import org.junit.jupiter.api.Test;

class SellerItemFlowTest {

    @Test
    void rejectsSaveWhenNoSelectedItem() {
        SellerItemFlow flow = new SellerItemFlow();

        SellerItemSaveDecision decision = flow.validateSaveInput(
                null,
                false,
                "ELECTRONICS",
                "Laptop",
                "Gaming",
                "1500"
        );

        assertFalse(decision.shouldSendRequest());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenItemIsLocked() {
        SellerItemFlow flow = new SellerItemFlow();
        Item selectedItem = new Electronics(10L, "Laptop", "Gaming", 1200.0, 1L);

        SellerItemSaveDecision decision = flow.validateSaveInput(
                selectedItem,
                true,
                "ELECTRONICS",
                "Laptop",
                "Gaming",
                "1500"
        );

        assertFalse(decision.shouldSendRequest());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenPriceIsNotNumber() {
        SellerItemFlow flow = new SellerItemFlow();
        Item selectedItem = new Electronics(10L, "Laptop", "Gaming", 1200.0, 1L);

        SellerItemSaveDecision decision = flow.validateSaveInput(
                selectedItem,
                false,
                "ELECTRONICS",
                "Laptop",
                "Gaming",
                "abc"
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Giá khởi điểm phải là số lớn hơn 0.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenPriceIsNotPositive() {
        SellerItemFlow flow = new SellerItemFlow();
        Item selectedItem = new Electronics(10L, "Laptop", "Gaming", 1200.0, 1L);

        SellerItemSaveDecision decision = flow.validateSaveInput(
                selectedItem,
                false,
                "ELECTRONICS",
                "Laptop",
                "Gaming",
                "0"
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Giá khởi điểm phải là số lớn hơn 0.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenTypeMissing() {
        SellerItemFlow flow = new SellerItemFlow();
        Item selectedItem = new Electronics(10L, "Laptop", "Gaming", 1200.0, 1L);

        SellerItemSaveDecision decision = flow.validateSaveInput(
                selectedItem,
                false,
                null,
                "Laptop",
                "Gaming",
                "1000"
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Vui lòng nhập đủ loại và tên sản phẩm.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenNameBlank() {
        SellerItemFlow flow = new SellerItemFlow();
        Item selectedItem = new Electronics(10L, "Laptop", "Gaming", 1200.0, 1L);

        SellerItemSaveDecision decision = flow.validateSaveInput(
                selectedItem,
                false,
                "ELECTRONICS",
                "   ",
                "Gaming",
                "1000"
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Vui lòng nhập đủ loại và tên sản phẩm.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void validSaveBuildsUpdateItemRequest() {
        SellerItemFlow flow = new SellerItemFlow();
        Item selectedItem = new Electronics(10L, "Old", "Old", 500.0, 1L);

        SellerItemSaveDecision decision = flow.validateSaveInput(
                selectedItem,
                false,
                "ELECTRONICS",
                "  Laptop  ",
                "  Gaming  ",
                "1500"
        );

        assertTrue(decision.shouldSendRequest());
        assertNull(decision.errorMessage());
        assertNotNull(decision.request());
        UpdateItemRequest request = decision.request();
        assertEquals(10L, request.getItemId());
        assertEquals("ELECTRONICS", request.getType());
        assertEquals("Laptop", request.getName());
        assertEquals("  Gaming  ", request.getDescription());
        assertEquals(1500.0, request.getStartingPrice());
    }

    @Test
    void buildUpdatedItemMapsArtType() {
        SellerItemFlow flow = new SellerItemFlow();
        UpdateItemRequest request = new UpdateItemRequest(77L, "ART", "Mona", "Painting", 9000.0);

        Item item = flow.buildUpdatedItem(request, 5L);

        assertTrue(item instanceof Art);
        assertEquals(77L, item.getId());
        assertEquals("Mona", item.getName());
        assertEquals("Painting", item.getDescription());
        assertEquals(9000.0, item.getStartingPrice());
        assertEquals(5L, item.getOwnerId());
    }

    @Test
    void buildUpdatedItemMapsVehicleType() {
        SellerItemFlow flow = new SellerItemFlow();
        UpdateItemRequest request = new UpdateItemRequest(88L, "VEHICLE", "Car", "Sedan", 12000.0);

        Item item = flow.buildUpdatedItem(request, 7L);

        assertTrue(item instanceof Vehicle);
        assertEquals(88L, item.getId());
        assertEquals("Car", item.getName());
        assertEquals("Sedan", item.getDescription());
        assertEquals(12000.0, item.getStartingPrice());
        assertEquals(7L, item.getOwnerId());
    }

    @Test
    void buildUpdatedItemFallsBackToElectronicsType() {
        SellerItemFlow flow = new SellerItemFlow();
        UpdateItemRequest request = new UpdateItemRequest(99L, "UNKNOWN", "Phone", "Flagship", 2000.0);

        Item item = flow.buildUpdatedItem(request, 9L);

        assertTrue(item instanceof Electronics);
        assertEquals(99L, item.getId());
        assertEquals("Phone", item.getName());
        assertEquals("Flagship", item.getDescription());
        assertEquals(2000.0, item.getStartingPrice());
        assertEquals(9L, item.getOwnerId());
    }
}
