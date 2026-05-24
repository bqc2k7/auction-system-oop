package com.auction.client.controller.subview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.network.dto.GetUsersResponse;
import com.auction.network.dto.UserSummary;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AdminUserManagementViewControllerTest {

    @BeforeAll
    static void startJavaFx() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException ignored) {
            latch.countDown();
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void userRowExposesDisplayValuesAndRawState() {
        UserSummary activeBidder = new UserSummary(11L, "alice", "a@test.local", "BIDDER", false);
        UserSummary bannedSeller = new UserSummary(12L, "bob", "b@test.local", "SELLER", true);

        AdminUserManagementViewController.UserRow activeRow =
                new AdminUserManagementViewController.UserRow(activeBidder);
        AdminUserManagementViewController.UserRow bannedRow =
                new AdminUserManagementViewController.UserRow(bannedSeller);

        assertEquals("11", activeRow.idProperty().get());
        assertEquals("alice", activeRow.usernameProperty().get());
        assertEquals("a@test.local", activeRow.emailProperty().get());
        assertEquals("BIDDER", activeRow.roleProperty().get());
        assertEquals("Hoạt động", activeRow.statusProperty().get());
        assertEquals(11L, activeRow.getId());
        assertFalse(activeRow.isBanned());
        assertEquals("BIDDER", activeRow.getRole());

        assertEquals("Bị khóa", bannedRow.statusProperty().get());
        assertTrue(bannedRow.isBanned());
        assertEquals("SELLER", bannedRow.getRole());
    }

    @Test
    void handleGetUsersResponseUpdatesTableForSuccess() throws Exception {
        runOnFxThread(() -> {
            AdminUserManagementViewController controller = newController();
            GetUsersResponse response = new GetUsersResponse(List.of(
                    new UserSummary(4L, "user", "u@test.local", "BIDDER", false)
            ));

            invoke(controller, "handleGetUsersResponse", response);

            assertEquals(1, table(controller).getItems().size());
            assertEquals("user", table(controller).getItems().get(0).usernameProperty().get());
        });
    }

    @Test
    void selectingAdminDisablesToggleButtonAndSelectingUserEnablesIt() throws Exception {
        runOnFxThread(() -> {
            AdminUserManagementViewController controller = newController();
            setField(MainApp.class, "globalClient", new ConnectedClientStub());
            controller.initialize();

            Button toggleBanButton = (Button) getField(controller, "toggleBanButton");
            invoke(controller, "updateTable", List.of(
                    new UserSummary(1L, "admin", "admin@test.local", "ADMIN", false),
                    new UserSummary(2L, "seller", "seller@test.local", "SELLER", true),
                    new UserSummary(3L, "bidder", "bidder@test.local", "BIDDER", false)
            ));

            table(controller).getSelectionModel().select(0);
            assertTrue(toggleBanButton.isDisable());

            table(controller).getSelectionModel().select(1);
            assertFalse(toggleBanButton.isDisable());
            assertEquals("Mở khóa", toggleBanButton.getText());

            table(controller).getSelectionModel().select(2);
            assertFalse(toggleBanButton.isDisable());
            assertEquals("Khóa tài khoản", toggleBanButton.getText());
        });
    }

    @Test
    void applyFilterFiltersByUsernameAndEmail() throws Exception {
        runOnFxThread(() -> {
            AdminUserManagementViewController controller = newController();
            invoke(controller, "handleGetUsersResponse", new GetUsersResponse(List.of(
                    new UserSummary(1L, "admin", "admin@test.local", "ADMIN", false),
                    new UserSummary(2L, "seller", "seller@test.local", "SELLER", true),
                    new UserSummary(3L, "bidder", "bid@test.local", "BIDDER", false)
            )));

            searchField(controller).setText("sell");
            invoke(controller, "applyFilter");
            assertEquals(1, table(controller).getItems().size());
            assertEquals("seller", table(controller).getItems().get(0).usernameProperty().get());

            searchField(controller).setText("bid@test.local");
            invoke(controller, "applyFilter");
            assertEquals(1, table(controller).getItems().size());
            assertEquals("bidder", table(controller).getItems().get(0).usernameProperty().get());
        });
    }

    private static AdminUserManagementViewController newController() {
        AdminUserManagementViewController controller = new AdminUserManagementViewController();
        try {
            setField(controller, "searchField", new TextField());
            setField(
                    controller,
                    "userTable",
                    new TableView<AdminUserManagementViewController.UserRow>()
            );
            setField(
                    controller,
                    "idColumn",
                    new TableColumn<AdminUserManagementViewController.UserRow, String>()
            );
            setField(
                    controller,
                    "usernameColumn",
                    new TableColumn<AdminUserManagementViewController.UserRow, String>()
            );
            setField(
                    controller,
                    "emailColumn",
                    new TableColumn<AdminUserManagementViewController.UserRow, String>()
            );
            setField(
                    controller,
                    "roleColumn",
                    new TableColumn<AdminUserManagementViewController.UserRow, String>()
            );
            setField(
                    controller,
                    "statusColumn",
                    new TableColumn<AdminUserManagementViewController.UserRow, String>()
            );
            setField(controller, "toggleBanButton", new Button());
            setField(controller, "callbacks", new DashboardCallbacks() {
                @Override
                public void onSearchChanged(String query, String status) {
                }

                @Override
                public void onRefreshRequested() {
                }

                @Override
                public void onAuctionRowClicked(Long auctionId) {
                }

                @Override
                public void onDeleteAuctionRequested(Long auctionId) {
                }

                @Override
                public void onCreateItemRequested() {
                }

                @Override
                public void onCreateAuctionRequested() {
                }

                @Override
                public void onPlaceBidRequested(Long auctionId, double amount) {
                }

                @Override
                public void onToggleAutoBidRequested(Long auctionId, Double maxAmountOrNull) {
                }

                @Override
                public void onBackRequested() {
                }
            });
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static TableView<AdminUserManagementViewController.UserRow> table(
            AdminUserManagementViewController controller
    ) {
        return (TableView<AdminUserManagementViewController.UserRow>) getField(controller, "userTable");
    }

    private static TextField searchField(AdminUserManagementViewController controller) {
        return (TextField) getField(controller, "searchField");
    }

    private static void runOnFxThread(FxTask task) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                errorRef.set(t);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(5, TimeUnit.SECONDS)) {
            throw new AssertionError("Timed out waiting FX task");
        }
        Throwable error = errorRef.get();
        if (error instanceof Exception exception) {
            throw exception;
        }
        if (error instanceof Error err) {
            throw err;
        }
        if (error != null) {
            throw new RuntimeException(error);
        }
    }

    private static Object invoke(Object target, String methodName, Object... args) {
        try {
            Method method = findMethod(target.getClass(), methodName, args.length);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Method findMethod(Class<?> type, String methodName, int parameterCount) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }
        throw new IllegalArgumentException("Method not found: " + methodName + "/" + parameterCount);
    }

    private static Object getField(Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static void setField(Class<?> targetClass, String fieldName, Object value) {
        try {
            Field field = targetClass.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(null, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static final class ConnectedClientStub extends Client {
        @Override
        public boolean isConnected() {
            return true;
        }

        @Override
        public void sendRequestWithTimeout(Object request, Consumer<Object> callback, int timeoutSeconds) {
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }
}
