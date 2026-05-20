package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.model.Art;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CreateAuctionDialogControllerTest {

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
    void parseSelectedItemIdParsesValidAndRejectsInvalidValues() throws Exception {
        runOnFxThread(() -> {
            CreateAuctionDialogController controller = newController();
            ComboBox<String> itemComboBox = combo(controller);

            itemComboBox.setValue("123 - Item A");
            assertEquals(123L, invoke(controller, "parseSelectedItemId"));

            itemComboBox.setValue("abc - Item A");
            assertNull(invoke(controller, "parseSelectedItemId"));

            itemComboBox.setValue(" ");
            assertNull(invoke(controller, "parseSelectedItemId"));

            itemComboBox.setValue(null);
            assertNull(invoke(controller, "parseSelectedItemId"));
        });
    }

    @Test
    void parseMinStepAcceptsPositiveAndRejectsNonPositiveOrInvalid() throws Exception {
        runOnFxThread(() -> {
            CreateAuctionDialogController controller = newController();
            TextField minStepField = minStep(controller);

            minStepField.setText("1500.5");
            assertEquals(1500.5, (Double) invoke(controller, "parseMinStep"), 0.001);

            minStepField.setText("0");
            assertNull(invoke(controller, "parseMinStep"));

            minStepField.setText("-2");
            assertNull(invoke(controller, "parseMinStep"));

            minStepField.setText("abc");
            assertNull(invoke(controller, "parseMinStep"));

            minStepField.setText("   ");
            assertNull(invoke(controller, "parseMinStep"));
        });
    }

    @Test
    void buildStartTimeReturnsFutureAndRejectsPastSelection() throws Exception {
        runOnFxThread(() -> {
            CreateAuctionDialogController controller = newController();
            Spinner<Integer> hourSpinner = hour(controller);
            Spinner<Integer> minuteSpinner = minute(controller);

            LocalDateTime now = LocalDateTime.now();
            LocalDateTime future = now.plusMinutes(2);
            hourSpinner.getValueFactory().setValue(future.getHour());
            minuteSpinner.getValueFactory().setValue(future.getMinute());
            assertTrue(((LocalDateTime) invoke(controller, "buildStartTime")).isAfter(now.minusSeconds(1)));

            LocalDateTime past = now.minusMinutes(2);
            hourSpinner.getValueFactory().setValue(past.getHour());
            minuteSpinner.getValueFactory().setValue(past.getMinute());
            assertNull(invoke(controller, "buildStartTime"));
        });
    }

    @Test
    void setAssignedItemIdsFiltersOutAssignedAndNonOwnedItems() throws Exception {
        runOnFxThread(() -> {
            MainApp.setCurrentUser(new Bidder(5L, "seller", "pw", "s@test.local", "HN"));
            Item ownedFree = new Art(11L, "A", "d", 1000.0, 5L);
            Item ownedAssigned = new Electronics(12L, "B", "d", 2000.0, 5L);
            Item otherOwner = new Art(13L, "C", "d", 3000.0, 9L);
            MainApp.replaceCachedItems(List.of(ownedFree, ownedAssigned, otherOwner));

            CreateAuctionDialogController controller = newController();

            invoke(controller, "loadCachedItems");
            assertEquals(2, combo(controller).getItems().size());

            controller.setAssignedItemIds(Set.of(12L));

            assertEquals(1, combo(controller).getItems().size());
            assertEquals("11 - A", combo(controller).getItems().get(0));
        });
    }

    @Test
    void updateStartPriceDisplayShowsFallbackWhenItemMissing() throws Exception {
        runOnFxThread(() -> {
            MainApp.setCurrentUser(new Bidder(5L, "seller", "pw", "s@test.local", "HN"));
            MainApp.replaceCachedItems(List.of(new Art(11L, "A", "d", 1000.0, 5L)));
            CreateAuctionDialogController controller = newController();

            combo(controller).setValue("99 - Missing");
            invoke(controller, "updateStartPriceDisplay");
            assertTrue(price(controller).getText().contains("Item #99"));

            combo(controller).setValue(null);
            invoke(controller, "updateStartPriceDisplay");
            assertEquals("Chọn item hợp lệ", price(controller).getText());
        });
    }

    private static CreateAuctionDialogController newController() {
        CreateAuctionDialogController controller = new CreateAuctionDialogController();
        try {
            setField(controller, "itemComboBox", new ComboBox<String>());
            setField(controller, "startPriceLabel", new Label());
            setField(controller, "minStepField", new TextField());
            setField(controller, "durationSpinner", spinner(60));
            setField(controller, "startHourSpinner", spinner(LocalDateTime.now().getHour()));
            setField(controller, "startMinuteSpinner", spinner(LocalDateTime.now().getMinute()));
            setField(controller, "errorLabel", new Label());
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static Spinner<Integer> spinner(int initial) {
        Spinner<Integer> spinner = new Spinner<>();
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 720, initial));
        return spinner;
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<String> combo(CreateAuctionDialogController controller) {
        return (ComboBox<String>) getField(controller, "itemComboBox");
    }

    private static TextField minStep(CreateAuctionDialogController controller) {
        return (TextField) getField(controller, "minStepField");
    }

    private static Label price(CreateAuctionDialogController controller) {
        return (Label) getField(controller, "startPriceLabel");
    }

    @SuppressWarnings("unchecked")
    private static Spinner<Integer> hour(CreateAuctionDialogController controller) {
        return (Spinner<Integer>) getField(controller, "startHourSpinner");
    }

    @SuppressWarnings("unchecked")
    private static Spinner<Integer> minute(CreateAuctionDialogController controller) {
        return (Spinner<Integer>) getField(controller, "startMinuteSpinner");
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
