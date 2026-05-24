package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.dto.ErrorResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LoginControllerTest {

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
    void handleLoginRejectsMissingCredentials() throws Exception {
        runOnFxThread(() -> {
            LoginController controller = newController();
            setField(MainApp.class, "globalClient", null);

            ((TextField) getField(controller, "usernameField")).setText(" ");
            ((PasswordField) getField(controller, "passwordField")).setText("");

            invoke(controller, "handleLogin", new Object[] {null});

            assertEquals(
                    "Vui lòng nhập đầy đủ tài khoản và mật khẩu!",
                    message(controller).getText()
            );
        });
    }

    @Test
    void handleLoginRejectsDisconnectedClient() throws Exception {
        runOnFxThread(() -> {
            LoginController controller = newController();
            setField(MainApp.class, "globalClient", new DisconnectedClientStub());

            ((TextField) getField(controller, "usernameField")).setText("alice");
            ((PasswordField) getField(controller, "passwordField")).setText("secret");

            invoke(controller, "handleLogin", new Object[] {null});

            assertEquals("Không thể kết nối Server!", message(controller).getText());
        });
    }

    @Test
    void handleLoginResponseShowsErrorAndInvalidMessages() throws Exception {
        runOnFxThread(() -> {
            LoginController controller = newController();

            invoke(controller, "handleLoginResponse", null, new ErrorResponse("sai tài khoản"));
            assertEquals("sai tài khoản", message(controller).getText());

            invoke(controller, "handleLoginResponse", null, new Object());
            assertEquals("Phản hồi đăng nhập không hợp lệ!", message(controller).getText());
        });
    }

    @Test
    void loginViewUsesDedicatedLoginStyles() throws Exception {
        String fxml = new String(
                getClass().getResourceAsStream("/com/auction/client/view/login-view.fxml").readAllBytes(),
                StandardCharsets.UTF_8);

        assertTrue(fxml.contains("login-card"));
        assertTrue(fxml.contains("login-icon-badge"));
        assertTrue(fxml.contains("login-input-row"));
        assertTrue(fxml.contains("login-button-stack"));
    }

    @Test
    void loginViewUsesExpandedInputAndButtonSize() throws Exception {
        String fxml = new String(
                getClass().getResourceAsStream("/com/auction/client/view/login-view.fxml").readAllBytes(),
                StandardCharsets.UTF_8);

        assertTrue(fxml.contains("prefWidth=\"336.0\""));
        assertTrue(fxml.contains("prefHeight=\"44.0\""));
        assertTrue(fxml.contains("minHeight=\"44.0\""));
    }

    @Test
    void loginStylesUseSharperCardAndBrighterPrimaryButton() throws Exception {
        String css = new String(
                getClass().getResourceAsStream("/com/auction/client/view/styles/auth.css").readAllBytes(),
                StandardCharsets.UTF_8);

        assertTrue(css.contains("-fx-border-color: rgba(0, 191, 255, 0.15);"));
        assertTrue(css.contains("-fx-border-width: 1px;"));
        assertTrue(css.contains("linear-gradient(to right, #00f2fe, #4facfe)"));
        assertTrue(css.contains("-fx-letter-spacing: 1.2px;"));
    }

    @Test
    void loginStylesApplyFinalVisualPolish() throws Exception {
        String css = new String(
                getClass().getResourceAsStream("/com/auction/client/view/styles/auth.css").readAllBytes(),
                StandardCharsets.UTF_8);

        assertTrue(css.contains("-fx-font-weight: bolder;"));
        assertTrue(css.contains("rgba(0, 242, 254, 0.22)"));
        assertTrue(css.contains("-fx-border-color: rgba(71, 85, 105, 0.4);"));
        assertTrue(css.contains("-fx-border-color: #00f2fe;"));
        assertTrue(css.contains("-fx-text-fill: #7dd3fc;"));
        assertTrue(css.contains("-fx-border-color: #38bdf8;"));
    }

    @Test
    void loginStylesApplyMicroDetailFinishing() throws Exception {
        String css = new String(
                getClass().getResourceAsStream("/com/auction/client/view/styles/auth.css").readAllBytes(),
                StandardCharsets.UTF_8);

        assertTrue(css.contains("-fx-background-radius: 27;"));
        assertTrue(css.contains("-fx-padding: 0 0 0 4;"));
        assertTrue(css.contains("three-pass-box"));
        assertTrue(css.contains("rgba(0, 242, 254, 0.52)"));
        assertTrue(css.contains("rgba(0, 242, 254, 0.58)"));
        assertTrue(css.contains(" 28, 0.12, 0, 8"));
        assertTrue(css.contains(" 30, 0.14, 0, 9"));
    }

    private static LoginController newController() {
        LoginController controller = new LoginController();
        try {
            setField(controller, "usernameField", new TextField());
            setField(controller, "passwordField", new PasswordField());
            setField(controller, "messageLabel", new Label());
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static Label message(LoginController controller) {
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
