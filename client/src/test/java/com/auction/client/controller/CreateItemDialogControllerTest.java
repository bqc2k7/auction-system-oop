package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.network.dto.ErrorResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CreateItemDialogControllerTest {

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
    }

    @Test
    void initializeSetsDefaultCategories() throws Exception {
        runOnFxThread(() -> {
            CreateItemDialogController controller = newController();

            controller.initialize();

            ComboBox<String> categoryComboBox = category(controller);
            assertEquals(List.of("ELECTRONICS", "VEHICLE", "ART"), categoryComboBox.getItems());
            assertEquals("ELECTRONICS", categoryComboBox.getValue());
        });
    }

    @Test
    void handleSubmitRejectsMissingRequiredFieldsBeforeNetwork() throws Exception {
        runOnFxThread(() -> {
            CreateItemDialogController controller = newController();
            Label errorLabel = error(controller);

            setForm(controller, "", "ELECTRONICS", "1000", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});
            assertEquals("Vui lòng nhập tên sản phẩm!", errorLabel.getText());

            setForm(controller, "Item", null, "1000", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});
            assertEquals("Vui lòng chọn danh mục sản phẩm!", errorLabel.getText());

            setForm(controller, "Item", "ART", "", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});
            assertEquals("Vui lòng chọn giá khởi điểm!", errorLabel.getText());
        });
    }

    @Test
    void handleSubmitRejectsInvalidPricesBeforeNetwork() throws Exception {
        runOnFxThread(() -> {
            CreateItemDialogController controller = newController();
            Label errorLabel = error(controller);

            setForm(controller, "Item", "ART", "0", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});
            assertEquals("Giá khởi điểm phải lớn hơn 0!", errorLabel.getText());

            setForm(controller, "Item", "ART", "-10", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});
            assertEquals("Giá khởi điểm phải lớn hơn 0!", errorLabel.getText());

            setForm(controller, "Item", "ART", "abc", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});
            assertEquals("Giá phải là một số!", errorLabel.getText());
        });
    }

    @Test
    void handleSubmitRejectsDisconnectedClientAfterValidInput() throws Exception {
        runOnFxThread(() -> {
            CreateItemDialogController controller = newController();

            setForm(controller, "Item", "ART", "1000", "desc");
            invoke(controller, "handleSubmit", new Object[] {null});

            assertEquals("Lỗi kết nối Server!", error(controller).getText());
        });
    }

    @Test
    void handleCreateItemResponseShowsServerErrorAndInvalidResponse() throws Exception {
        runOnFxThread(() -> {
            CreateItemDialogController controller = newController();

            invoke(controller, "handleCreateItemResponse", new ErrorResponse("bad"));
            assertEquals("Lỗi: bad", error(controller).getText());

            invoke(controller, "handleCreateItemResponse", new Object());
            assertEquals("Phản hồi tạo sản phẩm không hợp lệ!", error(controller).getText());
        });
    }

    @Test
    void setOnSuccessCallbackStoresCallbackWithoutRunningIt() throws Exception {
        runOnFxThread(() -> {
            CreateItemDialogController controller = newController();
            AtomicReference<Boolean> called = new AtomicReference<>(false);

            controller.setOnSuccessCallback(() -> called.set(true));

            assertFalse(called.get());
        });
    }

    private static CreateItemDialogController newController() {
        CreateItemDialogController controller = new CreateItemDialogController();
        try {
            setField(controller, "itemNameField", new TextField());
            setField(controller, "categoryComboBox", new ComboBox<String>());
            setField(controller, "priceField", new TextField());
            setField(controller, "descriptionArea", new TextArea());
            setField(controller, "errorLabel", new Label());
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setForm(
            CreateItemDialogController controller,
            String name,
            String category,
            String price,
            String description
    ) {
        ((TextField) getField(controller, "itemNameField")).setText(name);
        category(controller).setValue(category);
        ((TextField) getField(controller, "priceField")).setText(price);
        ((TextArea) getField(controller, "descriptionArea")).setText(description);
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<String> category(CreateItemDialogController controller) {
        return (ComboBox<String>) getField(controller, "categoryComboBox");
    }

    private static Label error(CreateItemDialogController controller) {
        return (Label) getField(controller, "errorLabel");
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
