package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RegisterControllerTest {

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
    void initializeSetsDefaultRoleOptions() throws Exception {
        runOnFxThread(() -> {
            RegisterController controller = newController();

            controller.initialize();

            assertTrue(bidder(controller).isSelected());
            assertTrue(!seller(controller).isSelected());
        });
    }

    @Test
    void handleRegisterRejectsMissingDataAndPasswordMismatch() throws Exception {
        runOnFxThread(() -> {
            RegisterController controller = newController();

            setForm(controller, "", "pw", "pw", "Bidder");
            invoke(controller, "handleRegister", new Object[] {null});
            assertEquals("Vui lòng nhập đầy đủ thông tin!", message(controller).getText());

            setForm(controller, "alice", "pw1", "pw2", "Seller");
            invoke(controller, "handleRegister", new Object[] {null});
            assertEquals("Mật khẩu xác nhận không khớp!", message(controller).getText());
        });
    }

    @Test
    void handleRegisterRejectsDisconnectedClient() throws Exception {
        runOnFxThread(() -> {
            RegisterController controller = newController();
            setField(MainApp.class, "globalClient", new DisconnectedClientStub());

            setForm(controller, "alice", "pw", "pw", "Bidder");
            invoke(controller, "handleRegister", new Object[] {null});

            assertEquals("Lỗi kết nối: Server không khả dụng.", message(controller).getText());
            assertEquals(Color.RED, message(controller).getTextFill());
        });
    }

    @Test
    void handleRegisterResponseHandlesSuccessErrorAndInvalid() throws Exception {
        runOnFxThread(() -> {
            RegisterController controller = newController();
            ((Button) getField(controller, "registerButton")).setDisable(true);
            ((Button) getField(controller, "backButton")).setDisable(true);

            invoke(controller, "handleRegisterResponse", "alice", "Bidder", new SuccessResponse("ok"));
            assertEquals("ok. Hãy quay lại để đăng nhập.", message(controller).getText());
            assertEquals(Color.GREEN, message(controller).getTextFill());
            assertFalseButtonDisabled(controller);

            ((Button) getField(controller, "registerButton")).setDisable(true);
            ((Button) getField(controller, "backButton")).setDisable(true);
            invoke(controller, "handleRegisterResponse", "alice", "Bidder", new ErrorResponse("duplicate"));
            assertEquals("duplicate", message(controller).getText());
            assertEquals(Color.RED, message(controller).getTextFill());
            assertFalseButtonDisabled(controller);

            ((Button) getField(controller, "registerButton")).setDisable(true);
            ((Button) getField(controller, "backButton")).setDisable(true);
            invoke(controller, "handleRegisterResponse", "alice", "Bidder", new Object());
            assertEquals("Phản hồi đăng ký không hợp lệ!", message(controller).getText());
            assertEquals(Color.RED, message(controller).getTextFill());
            assertFalseButtonDisabled(controller);
        });
    }

    private static void assertFalseButtonDisabled(RegisterController controller) {
        Button registerButton = (Button) getField(controller, "registerButton");
        Button backButton = (Button) getField(controller, "backButton");
        if (registerButton.isDisable() || backButton.isDisable()) {
            throw new AssertionError("Buttons should be enabled");
        }
    }

    private static RegisterController newController() {
        RegisterController controller = new RegisterController();
        try {
            setField(controller, "usernameField", new TextField());
            setField(controller, "passwordField", new PasswordField());
            setField(controller, "confirmPasswordField", new PasswordField());
            setField(controller, "bidderToggle", new ToggleButton("Bidder"));
            setField(controller, "sellerToggle", new ToggleButton("Seller"));
            setField(controller, "messageLabel", new Label());
            setField(controller, "registerButton", new Button());
            setField(controller, "backButton", new Button());
            controller.initialize();
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setForm(
            RegisterController controller,
            String username,
            String password,
            String confirmPassword,
            String role
    ) {
        ((TextField) getField(controller, "usernameField")).setText(username);
        ((PasswordField) getField(controller, "passwordField")).setText(password);
        ((PasswordField) getField(controller, "confirmPasswordField")).setText(confirmPassword);
        if ("Seller".equals(role) || "SELLER".equals(role)) {
            seller(controller).setSelected(true);
        } else if ("Bidder".equals(role) || "BIDDER".equals(role)) {
            bidder(controller).setSelected(true);
        }
    }

    private static ToggleButton bidder(RegisterController controller) {
        return (ToggleButton) getField(controller, "bidderToggle");
    }

    private static ToggleButton seller(RegisterController controller) {
        return (ToggleButton) getField(controller, "sellerToggle");
    }

    private static Label message(RegisterController controller) {
        return (Label) getField(controller, "messageLabel");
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

    private static final class DisconnectedClientStub extends Client {
        @Override
        public boolean isConnected() {
            return false;
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }
}
