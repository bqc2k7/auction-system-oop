package com.auction.service;

import com.auction.exception.AuthenticationException;
import com.auction.model.Bidder;
import com.auction.model.User;
import com.auction.util.AppConstant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class UserServiceTest {

    private static final Path USER_FILE = Path.of(AppConstant.USER_FILE);
    private static final Path BACKUP_FILE = Path.of(AppConstant.USER_FILE + ".test-backup");
    private static final String PASSWORD = "secret1";
    private static final String WRONG_PASSWORD = "wrongpw";
    private static final String EMAIL = "login-test@example.com";
    private static final String ADDRESS = "Ha Noi";

    private boolean hadOriginalUserFile;

    @BeforeEach
    void setUp() throws IOException {
        Path parent = USER_FILE.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        hadOriginalUserFile = Files.exists(USER_FILE);
        if (hadOriginalUserFile) {
            Files.copy(USER_FILE, BACKUP_FILE, StandardCopyOption.REPLACE_EXISTING);
        } else {
            Files.deleteIfExists(BACKUP_FILE);
        }
    }

    @AfterEach
    void tearDown() throws IOException {
        if (hadOriginalUserFile) {
            Files.move(BACKUP_FILE, USER_FILE, StandardCopyOption.REPLACE_EXISTING);
        } else {
            Files.deleteIfExists(USER_FILE);
            Files.deleteIfExists(BACKUP_FILE);
        }
    }

    @Test
    void testLogin_Success() {
        UserService userService = new UserServiceImpl();
        String username = uniqueUsername();

        userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

        User loggedInUser = userService.login(username.toUpperCase(), PASSWORD);

        assertEquals(username, loggedInUser.getUsername(),
                "Login phải trả về đúng user đã đăng ký");
        assertEquals("BIDDER", loggedInUser.getRole(),
                "Login phải giữ đúng role của user");
    }

    @Test
    void testLogin_ThrowsAuthenticationException_WhenPasswordWrong() {
        UserService userService = new UserServiceImpl();
        String username = uniqueUsername();

        userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

        assertThrows(AuthenticationException.class, () -> userService.login(username, WRONG_PASSWORD),
                "Login với sai password phải ném AuthenticationException");
    }

    private String uniqueUsername() {
        return "user" + Long.toHexString(System.nanoTime());
    }
}
