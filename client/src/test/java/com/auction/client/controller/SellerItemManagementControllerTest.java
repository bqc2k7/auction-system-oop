package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.model.Art;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.Vehicle;
import com.auction.network.dto.DeleteItemRequest;
import com.auction.network.dto.UpdateItemRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SellerItemManagementControllerTest {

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

    @AfterEach
    void tearDown() {
        MainApp.replaceCachedItems(List.of());
        MainApp.setCurrentUser(null);
    }

    @Test
    void setupBuildsRowsAndSelectsFirstItem() throws Exception {
        runOnFxThread(() -> {
            SellerItemManagementController controller = newController();
            Item unlockedItem = new Electronics(11L, "Laptop", "desc", 1200.0, 8L);
            Item lockedItem = new Art(12L, "Painting", "desc", 2400.0, 8L);

            controller.setup(List.of(unlockedItem, lockedItem), Set.of(12L), null);

            assertEquals(2, table(controller).getItems().size());
            assertEquals(0, table(controller).getSelectionModel().getSelectedIndex());
            assertFalse(table(controller).getSelectionModel().isEmpty());
            assertFalse(table(controller).getItems().get(0).locked());
            assertTrue(table(controller).getItems().get(1).locked());
        });
    }

    @Test
    void showItemWithNullSelectionClearsAndDisablesForm() throws Exception {
        runOnFxThread(() -> {
            SellerItemManagementController controller = newController();
            ComboBox<String> typeComboBox = (ComboBox<String>) getField(controller, "typeComboBox");
            TextField nameField = (TextField) getField(controller, "nameField");
            TextField priceField = (TextField) getField(controller, "priceField");
            TextArea descriptionArea = (TextArea) getField(controller, "descriptionArea");
            Button saveButton = (Button) getField(controller, "saveButton");
            Button deleteButton = (Button) getField(controller, "deleteButton");

            typeComboBox.setValue("ART");
            nameField.setText("abc");
            priceField.setText("123");
            descriptionArea.setText("desc");

            invoke(controller, "showItem", new Object[] {null});

            assertNull(typeComboBox.getValue());
            assertEquals("", nameField.getText());
            assertEquals("", priceField.getText());
            assertEquals("", descriptionArea.getText());
            assertTrue(saveButton.isDisable());
            assertTrue(deleteButton.isDisable());
        });
    }

    @Test
    void showItemDisplaysLockedMessageAndDisablesForm() throws Exception {
        runOnFxThread(() -> {
            SellerItemManagementController controller = newController();
            Item lockedItem = new Art(13L, "Art", "desc", 1500.0, 8L);
            SellerItemManagementController.ItemRow lockedRow =
                    new SellerItemManagementController.ItemRow(lockedItem, true);

            invoke(controller, "showItem", lockedRow);

            Label messageLabel = (Label) getField(controller, "messageLabel");
            assertTrue(((TextField) getField(controller, "nameField")).isDisable());
            assertTrue(((Button) getField(controller, "saveButton")).isDisable());
            assertTrue(messageLabel.getText().contains("không thể sửa/xóa"));
        });
    }

    @Test
    void parsePriceReturnsNullForInvalidValuesAndPositiveForValidInput() throws Exception {
        runOnFxThread(() -> {
            SellerItemManagementController controller = newController();
            TextField priceField = (TextField) getField(controller, "priceField");

            priceField.setText("abc");
            assertNull(invoke(controller, "parsePrice"));

            priceField.setText("0");
            assertNull(invoke(controller, "parsePrice"));

            priceField.setText("-10");
            assertNull(invoke(controller, "parsePrice"));

            priceField.setText("1200.5");
            assertEquals(1200.5, (Double) invoke(controller, "parsePrice"), 0.001);

            priceField.setText("1.200.000");
            assertEquals(1200000.0, (Double) invoke(controller, "parsePrice"), 0.001);
        });
    }

    @Test
    void applySuccessfulChangeUpdateReplacesSelectedRowAndCachesUpdatedItem() throws Exception {
        runOnFxThread(() -> {
            MainApp.setCurrentUser(new Bidder(88L, "seller", "pw", "s@test.local", "HN"));
            SellerItemManagementController controller = newController();
            Item existing = new Electronics(21L, "Old", "old", 1000.0, 88L);
            table(controller).getItems().add(new SellerItemManagementController.ItemRow(existing, false));
            table(controller).getSelectionModel().select(0);

            UpdateItemRequest request = new UpdateItemRequest(21L, "VEHICLE", "New Name", "New Desc", 3300.0);
            invoke(controller, "applySuccessfulChange", request);

            assertEquals(1, table(controller).getItems().size());
            SellerItemManagementController.ItemRow updatedRow = table(controller).getItems().get(0);
            Item updatedItem = updatedRow.item();
            assertInstanceOf(Vehicle.class, updatedItem);
            assertEquals("New Name", updatedItem.getName());
            assertEquals(3300.0, updatedItem.getStartingPrice(), 0.001);
            assertEquals(0, table(controller).getSelectionModel().getSelectedIndex());

            Item cached = MainApp.getCachedItem(21L);
            assertInstanceOf(Vehicle.class, cached);
            assertEquals("New Name", cached.getName());
        });
    }

    @Test
    void applySuccessfulChangeDeleteRemovesRowAndClearsForm() throws Exception {
        runOnFxThread(() -> {
            SellerItemManagementController controller = newController();
            Item existing = new Electronics(31L, "Old", "old", 1000.0, 88L);
            table(controller).getItems().add(new SellerItemManagementController.ItemRow(existing, false));
            table(controller).getSelectionModel().select(0);

            ComboBox<String> typeComboBox = (ComboBox<String>) getField(controller, "typeComboBox");
            TextField nameField = (TextField) getField(controller, "nameField");
            TextField priceField = (TextField) getField(controller, "priceField");
            TextArea descriptionArea = (TextArea) getField(controller, "descriptionArea");
            typeComboBox.setValue("ELECTRONICS");
            nameField.setText("filled");
            priceField.setText("123");
            descriptionArea.setText("filled");

            invoke(controller, "applySuccessfulChange", new DeleteItemRequest(31L));

            assertTrue(table(controller).getItems().isEmpty());
            assertNull(typeComboBox.getValue());
            assertEquals("", nameField.getText());
            assertEquals("", priceField.getText());
            assertEquals("", descriptionArea.getText());
            assertTrue(((Button) getField(controller, "saveButton")).isDisable());
            assertTrue(((Button) getField(controller, "deleteButton")).isDisable());
        });
    }

    @Test
    void buildItemFallsBackToElectronicsForUnknownType() throws Exception {
        runOnFxThread(() -> {
            MainApp.setCurrentUser(new Bidder(99L, "seller", "pw", "s@test.local", "HN"));
            SellerItemManagementController controller = newController();

            UpdateItemRequest request = new UpdateItemRequest(99L, "OTHER", "Name", "Desc", 777.0);
            Item built = (Item) invoke(controller, "buildItem", request);

            assertInstanceOf(Electronics.class, built);
            assertEquals(99L, built.getId());
            assertEquals(99L, built.getOwnerId());
        });
    }

    private static SellerItemManagementController newController() {
        SellerItemManagementController controller = new SellerItemManagementController();
        try {
            setField(controller, "itemTable", new TableView<SellerItemManagementController.ItemRow>());
            setField(controller, "idColumn", new TableColumn<SellerItemManagementController.ItemRow, String>());
            setField(controller, "nameColumn", new TableColumn<SellerItemManagementController.ItemRow, String>());
            setField(controller, "typeColumn", new TableColumn<SellerItemManagementController.ItemRow, String>());
            setField(controller, "priceColumn", new TableColumn<SellerItemManagementController.ItemRow, String>());
            setField(controller, "lockColumn", new TableColumn<SellerItemManagementController.ItemRow, String>());
            setField(controller, "typeComboBox", new ComboBox<String>());
            setField(controller, "nameField", new TextField());
            setField(controller, "priceField", new TextField());
            setField(controller, "descriptionArea", new TextArea());
            setField(controller, "messageLabel", new Label());
            setField(controller, "saveButton", new Button());
            setField(controller, "deleteButton", new Button());
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static TableView<SellerItemManagementController.ItemRow> table(SellerItemManagementController controller) {
        return (TableView<SellerItemManagementController.ItemRow>) getField(controller, "itemTable");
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

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }
}
