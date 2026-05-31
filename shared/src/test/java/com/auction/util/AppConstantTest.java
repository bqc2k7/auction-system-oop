package com.auction.util;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConstantTest {

    @Test
    void constantsAreAvailable() {
        assertNotNull(AppConstant.USER_FILE);
        assertNotNull(AppConstant.ITEM_FILE);
        assertNotNull(AppConstant.AUCTION_FILE);
        assertEquals(3, AppConstant.USERNAME_MIN_LENGTH);
        assertEquals(6, AppConstant.PASSWORD_MIN_LENGTH);
        assertEquals(3080, AppConstant.SERVER_PORT);
        assertTrue(AppConstant.ERR_USER_NULL.contains("User"));
    }

    @Test
    void privateConstructorCanBeInvoked() throws Exception {
        Constructor<AppConstant> constructor = AppConstant.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        AppConstant instance = constructor.newInstance();
        assertNotNull(instance);
    }
}
