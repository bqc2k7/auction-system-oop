package com.auction.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.model.Art;
import com.auction.model.Bidder;
import com.auction.model.Item;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MainAppTest {

    @AfterEach
    void tearDown() {
        MainApp.disconnectCurrentClient();
        MainApp.replaceCachedItems(List.of());
        MainApp.setCurrentUser(null);
    }

    @Test
    void cacheItemStoresItemById() {
        Item item = new Art(1L, "Painting", "Oil", 1000, 9L);

        MainApp.cacheItem(item);

        assertSame(item, MainApp.getCachedItem(1L));
        assertEquals(1, MainApp.getCachedItems().size());
    }

    @Test
    void cacheItemIgnoresNullAndNullId() {
        MainApp.cacheItem(null);
        MainApp.cacheItem(new Art(null, "Sketch", "Pencil", 100, 2L));

        assertEquals(0, MainApp.getCachedItems().size());
    }

    @Test
    void replaceCachedItemsClearsPreviousEntries() {
        MainApp.cacheItem(new Art(1L, "Old", "Desc", 100, 1L));
        Item replacement = new Art(2L, "New", "Desc", 200, 1L);

        MainApp.replaceCachedItems(List.of(replacement));

        assertNull(MainApp.getCachedItem(1L));
        assertSame(replacement, MainApp.getCachedItem(2L));
    }

    @Test
    void setCurrentUserStoresUserReference() {
        Bidder user = new Bidder(5L, "alice", "pw", "a@a.com", "addr");

        MainApp.setCurrentUser(user);

        assertSame(user, MainApp.getCurrentUser());
    }

    @Test
    void resetClientSessionClearsCurrentUser() {
        MainApp.setCurrentUser(new Bidder(5L, "alice", "pw", "a@a.com", "addr"));

        MainApp.resetClientSession();

        assertNull(MainApp.getCurrentUser());
    }

    @Test
    void resetClientSessionClearsItemCache() {
        MainApp.cacheItem(new Art(1L, "Painting", "Oil", 1000, 9L));

        MainApp.resetClientSession();

        assertTrue(MainApp.getCachedItems().isEmpty());
        assertNull(MainApp.getCachedItem(1L));
    }

    @Test
    void resetClientSessionReplacesClientInstance() {
        MainApp.resetClientSession();
        Client oldClient = MainApp.getGlobalClient();

        MainApp.resetClientSession();

        assertNotSame(oldClient, MainApp.getGlobalClient());
    }
}
