package com.auction.server.service;

import com.auction.exception.AuthenticationException;
import com.auction.exception.ValidationException;
import com.auction.model.Bidder;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.server.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class UserServiceTest {
  private static final String PASSWORD = "secret1";
  private static final String WRONG_PASSWORD = "wrongpw";
  private static final String EMAIL = "login-test@example.com";
  private static final String ADDRESS = "Ha Noi";

  private static class FakeUserRepository implements UserRepository {
    private final Map<Long, User> store = new HashMap<>();

    @Override
    public Map<Long, User> load() {
      return new HashMap<>(store);
    }

    @Override
    public void save(Collection<User> users) {
      // Giả lập save: lưu vào in-memory store, không ghi file
      store.clear();
      if (users != null) {
        for (User user : users) {
          store.put(user.getId(), user);
        }
      }
    }
  }

  private FakeUserRepository fakeRepo;
  private UserService userService;

  @BeforeEach
  void setUp() {
    fakeRepo = new FakeUserRepository();
    userService = new UserServiceImpl(fakeRepo);
  }

  @Test
  void testLoginSuccess() {
    String username = uniqueUsername();

    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    User loggedInUser = userService.login(username.toUpperCase(), PASSWORD);

    assertEquals(username, loggedInUser.getUsername(), "Login phải trả về đúng user đã đăng ký");
    assertEquals("BIDDER", loggedInUser.getRole(), "Login phải giữ đúng role của user");
  }

  @Test
  void testLoginThrowsAuthenticationExceptionWhenPasswordWrong() {
    String username = uniqueUsername();

    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    assertThrows(AuthenticationException.class,
        () -> userService.login(username, WRONG_PASSWORD),
        "Login với sai password phải ném AuthenticationException");
  }

  private String uniqueUsername() {
    return "user" + Long.toHexString(System.nanoTime());
  }

  @Test
  void testLoginThrowsAuthenticationExceptionWhenUserNotFound() {
    assertThrows(AuthenticationException.class,
        () -> userService.login("ghost-user", PASSWORD));
  }

  @Test
  void testRegisterDuplicateUsernameThrowsException() {
    String username = "duplicateUser";
    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    assertThrows(ValidationException.class,
        () -> userService.register(new Bidder(username, "newpass", "new@example.com", "Hanoi")),
        "Đăng ký trùng username phải ném ValidationException");
  }
  @Test
  void testRegisterNullUserThrowsException() {
    assertThrows(ValidationException.class, () -> userService.register(null));
  }

  @Test
  void testRegisterEmptyUsernameThrowsException() {
    assertThrows(ValidationException.class,
        () -> userService.register(new Bidder("", PASSWORD, EMAIL, ADDRESS)));
  }

  @Test
  void testRegisterInvalidEmailThrowsException() {
    assertThrows(ValidationException.class,
        () -> userService.register(new Bidder("user", PASSWORD, "invalid", ADDRESS)));
  }

  @Test
  void testRegisterWeakPasswordThrowsException() {
    assertThrows(ValidationException.class,
        () -> userService.register(new Bidder("user2", "12", EMAIL, ADDRESS)));
  }

  @Test
  void testDeleteUserRemovesUsernameIndex() {
    String username = uniqueUsername();
    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    User createdUser = userService.login(username, PASSWORD);
    userService.releaseSession(createdUser.getId());
    userService.deleteUser(createdUser.getId());

    assertThrows(AuthenticationException.class,
        () -> userService.login(username, PASSWORD));
  }

  @Test
  void testUpdateUserHashesPasswordAndRefreshesUsernameIndex() {
    String username = uniqueUsername();
    String newUsername = uniqueUsername();
    String newPassword = "secret2";
    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    User createdUser = userService.login(username, PASSWORD);
    userService.releaseSession(createdUser.getId());
    userService.updateUser(createdUser.getId(), newUsername, newPassword, "new@example.com", "Da Nang");

    assertThrows(AuthenticationException.class,
        () -> userService.login(username, PASSWORD));

    User updatedUser = userService.login(newUsername, newPassword);
    assertEquals(newUsername, updatedUser.getUsername());
  }

  @Test
  void testUpdateSellerSuccess() {
    String username = uniqueUsername();
    String newPassword = "seller2";
    userService.register(new Seller(username, PASSWORD, EMAIL, ADDRESS));

    User createdUser = userService.login(username, PASSWORD);
    userService.releaseSession(createdUser.getId());
    userService.updateUser(createdUser.getId(), username, newPassword, EMAIL, "Ho Chi Minh");

    User updatedUser = userService.login(username, newPassword);
    assertEquals("SELLER", updatedUser.getRole());
  }

  @Test
  void testUpdateUserToExistingUsernameThrowsValidationException() {
    String firstUsername = uniqueUsername();
    String secondUsername = uniqueUsername();

    userService.register(new Bidder(firstUsername, PASSWORD, EMAIL, ADDRESS));
    userService.register(new Seller(secondUsername, PASSWORD, "seller@example.com", ADDRESS));

    User firstUser = userService.login(firstUsername, PASSWORD);
    userService.releaseSession(firstUser.getId());

    assertThrows(ValidationException.class,
        () -> userService.updateUser(firstUser.getId(), secondUsername, "newpass1", "new@example.com", "Da Nang"),
        "Update username trùng với user khác phải bị từ chối");
  }

  @Test
  void testLoginRejectsSecondConcurrentSessionForSameUser() {
    String username = uniqueUsername();
    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    User firstSessionUser = userService.login(username, PASSWORD);

    assertThrows(AuthenticationException.class,
        () -> userService.login(username, PASSWORD),
        "Cùng một tài khoản không được đăng nhập đồng thời ở hai phiên");

    userService.releaseSession(firstSessionUser.getId());

    User secondSessionUser = userService.login(username, PASSWORD);
    assertEquals(firstSessionUser.getId(), secondSessionUser.getId());
  }

  @Test
  void testSetBannedPreventsLoginUntilUnbanned() {
    String username = uniqueUsername();
    userService.register(new Bidder(username, PASSWORD, EMAIL, ADDRESS));

    User createdUser = userService.login(username, PASSWORD);
    userService.releaseSession(createdUser.getId());
    userService.setBanned(createdUser.getId(), true);

    assertThrows(AuthenticationException.class,
        () -> userService.login(username, PASSWORD),
        "User bị ban không được đăng nhập");

    userService.setBanned(createdUser.getId(), false);

    User unbannedUser = userService.login(username, PASSWORD);
    assertEquals(createdUser.getId(), unbannedUser.getId());
  }

  @Test
  void testSetBannedNullUserIdThrowsValidationException() {
    assertThrows(ValidationException.class,
        () -> userService.setBanned(null, true));
  }

  @Test
  void testSetBannedUnknownUserThrowsValidationException() {
    assertThrows(ValidationException.class,
        () -> userService.setBanned(999L, true));
  }
}

