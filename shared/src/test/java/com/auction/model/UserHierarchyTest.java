package com.auction.model;

import com.auction.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserHierarchyTest {

    @Test
    void adminConstructorsAndRoleWork() {
        Admin admin = new Admin(1L, "admin", "secret123", "a@a.com", "HCM");

        assertEquals(1L, admin.getId());
        assertEquals("admin", admin.getUsername());
        assertEquals("secret123", admin.getPassword());
        assertEquals("a@a.com", admin.getEmail());
        assertEquals("HCM", admin.getAddress());
        assertEquals("ADMIN", admin.getRole());
    }

    @Test
    void bidderAndSellerRoleWork() {
        Bidder bidder = new Bidder("bid", "secret123", "b@b.com", "HN");
        Seller seller = new Seller("sell", "secret123", "s@s.com", "DN");

        assertEquals("BIDDER", bidder.getRole());
        assertEquals("SELLER", seller.getRole());
    }

    @Test
    void userSettersAndSetIdConstraintWork() {
        User user = new Bidder("bid", "secret123", "b@b.com", "HN");
        user.setId(100L);
        user.setPassword("newpass");
        user.setEmail("new@b.com");
        user.setAddress("Hue");

        assertEquals(100L, user.getId());
        assertEquals("newpass", user.getPassword());
        assertEquals("new@b.com", user.getEmail());
        assertEquals("Hue", user.getAddress());
        assertThrows(IllegalStateException.class, () -> user.setId(101L));
    }

    @Test
    void userEqualsAndHashCodeBasedOnId() {
        User first = new Admin(7L, "u1", "p", "u1@x.com", "A");
        User second = new Bidder(7L, "u2", "p", "u2@x.com", "B");
        User third = new Seller(8L, "u3", "p", "u3@x.com", "C");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, third);
        assertNotEquals(first, "not-user");
    }

    @Test
    void copyConstructorsWorkAndRejectNull() {
        Admin admin = new Admin(2L, "admin", "pw", "a@a.com", "HCM");
        Bidder bidder = new Bidder(3L, "bid", "pw", "b@b.com", "HN");
        Seller seller = new Seller(4L, "sell", "pw", "s@s.com", "DN");

        Admin adminCopy = new Admin(admin);
        Bidder bidderCopy = new Bidder(bidder);
        Seller sellerCopy = new Seller(seller);

        assertEquals(admin.getId(), adminCopy.getId());
        assertEquals(bidder.getUsername(), bidderCopy.getUsername());
        assertEquals(seller.getEmail(), sellerCopy.getEmail());

        ValidationException ex = assertThrows(ValidationException.class, () -> new Admin((Admin) null));
        assertTrue(ex.getMessage().contains("User null"));
    }
}
