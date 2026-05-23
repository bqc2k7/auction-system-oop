package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.Client;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.UpdateAuctionRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SellerAuctionManagementControllerTest {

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
    void applySuccessfulUpdateReplacesRowAndKeepsSelection() throws Exception {
        runOnFxThread(() -> {
            SellerAuctionManagementController controller = newController();
            Auction originalAuction = openAuction(11L, 101L);
            SellerAuctionManagementController.AuctionRow row =
                    new SellerAuctionManagementController.AuctionRow(originalAuction, "1");
            table(controller).getItems().add(row);
            table(controller).getSelectionModel().select(0);

            LocalDateTime newStart = LocalDateTime.now().plusHours(5);
            LocalDateTime newEnd = LocalDateTime.now().plusHours(7);
            UpdateAuctionRequest request = new UpdateAuctionRequest(11L, newStart, newEnd, 250.0);

            invoke(controller, "applySuccessfulChange", request);

            assertEquals(1, table(controller).getItems().size());
            SellerAuctionManagementController.AuctionRow updatedRow = table(controller).getItems().get(0);
            assertEquals(newStart, updatedRow.auction().getStartTime());
            assertEquals(newEnd, updatedRow.auction().getEndTime());
            assertEquals(250.0, updatedRow.auction().getMinStep(), 0.001);
            assertEquals(0, table(controller).getSelectionModel().getSelectedIndex());
        });
    }

    @Test
    void applySuccessfulDeleteRemovesSelectedRowAndClearsForm() throws Exception {
        runOnFxThread(() -> {
            SellerAuctionManagementController controller = newController();
            Auction originalAuction = openAuction(12L, 102L);
            table(controller).getItems().add(
                    new SellerAuctionManagementController.AuctionRow(originalAuction, "1")
            );
            table(controller).getSelectionModel().select(0);

            TextField startField = (TextField) getField(controller, "startField");
            TextField endField = (TextField) getField(controller, "endField");
            TextField minStepField = (TextField) getField(controller, "minStepField");
            startField.setText("x");
            endField.setText("y");
            minStepField.setText("z");

            invoke(controller, "applySuccessfulChange", new com.auction.network.dto.DeleteAuctionRequest(12L));

            assertTrue(table(controller).getItems().isEmpty());
            assertEquals("", startField.getText());
            assertEquals("", endField.getText());
            assertEquals("", minStepField.getText());
            assertTrue(((Button) getField(controller, "saveButton")).isDisable());
            assertTrue(((Button) getField(controller, "deleteButton")).isDisable());
        });
    }

    @Test
    void updateAuctionRowsUsesDashboardDisplayIds() throws Exception {
        runOnFxThread(() -> {
            SellerAuctionManagementController controller = newController();
            setField(controller, "sellerItemIds", java.util.Set.of(101L));
            setField(controller, "auctionDisplayIds", java.util.Map.of(21L, "2", 22L, "3"));

            Auction sellerAuction = openAuction(21L, 101L);
            List<com.auction.network.dto.AuctionSummary> summaries = List.of(
                    new com.auction.network.dto.AuctionSummary(
                            sellerAuction, null, null, 1000.0, java.util.Map.of())
            );

            invoke(controller, "updateAuctionRows", summaries);

            assertEquals("2", table(controller).getItems().get(0).displayId());
            assertEquals("2", table(controller).getItems().get(0).idProperty().get());
        });
    }

    @Test
    void updateAuctionRowsFiltersBySellerItemsAndSelectsFirstRow() throws Exception {
        runOnFxThread(() -> {
            SellerAuctionManagementController controller = newController();
            setField(controller, "sellerItemIds", java.util.Set.of(101L));

            Auction sellerAuction = openAuction(21L, 101L);
            Auction otherAuction = openAuction(22L, 202L);
            List<com.auction.network.dto.AuctionSummary> summaries = List.of(
                    new com.auction.network.dto.AuctionSummary(sellerAuction, null, null, 1000.0, java.util.Map.of()),
                    new com.auction.network.dto.AuctionSummary(otherAuction, null, null, 1000.0, java.util.Map.of())
            );

            invoke(controller, "updateAuctionRows", summaries);

            assertEquals(1, table(controller).getItems().size());
            assertEquals(21L, table(controller).getItems().get(0).auction().getId());
            assertFalse(table(controller).getSelectionModel().isEmpty());
        });
    }

    @Test
    void updateAuctionRowsWithNoSellerAuctionClearsTableSelection() throws Exception {
        runOnFxThread(() -> {
            SellerAuctionManagementController controller = newController();
            setField(controller, "sellerItemIds", java.util.Set.of(777L));

            table(controller).getItems().add(
                    new SellerAuctionManagementController.AuctionRow(openAuction(99L, 777L), "1")
            );
            table(controller).getSelectionModel().select(0);

            List<com.auction.network.dto.AuctionSummary> summaries = List.of(
                    new com.auction.network.dto.AuctionSummary(
                            openAuction(21L, 101L), null, null, 1000.0, java.util.Map.of())
            );

            invoke(controller, "updateAuctionRows", summaries);

            assertTrue(table(controller).getItems().isEmpty());
            assertTrue(table(controller).getSelectionModel().isEmpty());
        });
    }

    @Test
    void parseMinStepAcceptsFormattedMoney() throws Exception {
        runOnFxThread(() -> {
            SellerAuctionManagementController controller = newController();
            TextField minStepField = (TextField) getField(controller, "minStepField");

            minStepField.setText("2.500.000");

            assertEquals(2500000.0, (Double) invoke(controller, "parseMinStep"), 0.001);
        });
    }

    @Test
    void sendRequestShowsInvalidServerResponseMessage() throws Exception {
        SellerAuctionManagementController controller = newController();
        runOnFxThread(() -> {
            setField(controller, "client", new RespondingClientStub(new Object()));
            table(controller).getItems().add(
                    new SellerAuctionManagementController.AuctionRow(openAuction(31L, 301L), "1")
            );
            table(controller).getSelectionModel().select(0);

            invoke(controller, "sendRequest", new UpdateAuctionRequest(
                    31L,
                    LocalDateTime.now().plusHours(3),
                    LocalDateTime.now().plusHours(4),
                    150.0
            ), "ok");
        });
        waitForFxQueue();
        runOnFxThread(() -> {
            assertEquals("Phản hồi Server không hợp lệ.", ((Label) getField(controller, "messageLabel")).getText());
            assertFalse(((Button) getField(controller, "saveButton")).isDisable());
            assertFalse(((Button) getField(controller, "deleteButton")).isDisable());
        });
    }

    @Test
    void sendRequestShowsErrorResponseMessage() throws Exception {
        SellerAuctionManagementController controller = newController();
        runOnFxThread(() -> {
            setField(controller, "client", new RespondingClientStub(new ErrorResponse("bad input")));
            table(controller).getItems().add(
                    new SellerAuctionManagementController.AuctionRow(openAuction(32L, 302L), "1")
            );
            table(controller).getSelectionModel().select(0);

            invoke(controller, "sendRequest", new UpdateAuctionRequest(
                    32L,
                    LocalDateTime.now().plusHours(3),
                    LocalDateTime.now().plusHours(4),
                    150.0
            ), "ok");
        });
        waitForFxQueue();
        runOnFxThread(() -> {
            assertEquals("Lỗi: bad input", ((Label) getField(controller, "messageLabel")).getText());
            assertFalse(((Button) getField(controller, "saveButton")).isDisable());
            assertFalse(((Button) getField(controller, "deleteButton")).isDisable());
        });
    }

    private static SellerAuctionManagementController newController() {
        SellerAuctionManagementController controller = new SellerAuctionManagementController();
        try {
            setField(
                    controller,
                    "auctionTable",
                    new TableView<SellerAuctionManagementController.AuctionRow>()
            );
            setField(
                    controller,
                    "idColumn",
                    new TableColumn<SellerAuctionManagementController.AuctionRow, String>()
            );
            setField(
                    controller,
                    "itemColumn",
                    new TableColumn<SellerAuctionManagementController.AuctionRow, String>()
            );
            setField(
                    controller,
                    "statusColumn",
                    new TableColumn<SellerAuctionManagementController.AuctionRow, String>()
            );
            setField(
                    controller,
                    "startColumn",
                    new TableColumn<SellerAuctionManagementController.AuctionRow, String>()
            );
            setField(
                    controller,
                    "endColumn",
                    new TableColumn<SellerAuctionManagementController.AuctionRow, String>()
            );
            setField(
                    controller,
                    "minStepColumn",
                    new TableColumn<SellerAuctionManagementController.AuctionRow, String>()
            );
            setField(controller, "startField", new TextField());
            setField(controller, "endField", new TextField());
            setField(controller, "minStepField", new TextField());
            setField(controller, "messageLabel", new Label());
            setField(controller, "saveButton", new Button());
            setField(controller, "deleteButton", new Button());
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static TableView<SellerAuctionManagementController.AuctionRow> table(
            SellerAuctionManagementController controller
    ) {
        @SuppressWarnings("unchecked")
        TableView<SellerAuctionManagementController.AuctionRow> table =
                (TableView<SellerAuctionManagementController.AuctionRow>) getField(controller, "auctionTable");
        return table;
    }

    private static Auction openAuction(Long auctionId, Long itemId) {
        return new Auction(
                auctionId,
                itemId,
                1000.0,
                100.0,
                LocalDateTime.now().plusHours(1),
                LocalDateTime.now().plusHours(2),
                AuctionStatus.OPEN
        );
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

    private static void waitForFxQueue() {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting FX queue");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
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

    private static final class RespondingClientStub extends Client {
        private final Object response;

        private RespondingClientStub(Object response) {
            this.response = response;
        }

        @Override
        public boolean isConnected() {
            return true;
        }

        @Override
        public void sendRequestWithTimeout(Object request, Consumer<Object> callback, int timeoutSeconds) {
            callback.accept(response);
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }
}
