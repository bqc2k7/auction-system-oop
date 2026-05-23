package com.auction.client.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DialogStyleUtilTest {

    @BeforeAll
    static void startFx() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException ignored) {
            latch.countDown();
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void styleAlertAddsDashboardStylesheet() throws Exception {
        runOnFxThread(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            DialogStyleUtil.styleAlert(alert);
            assertTrue(alert.getDialogPane().getStylesheets().stream()
                    .anyMatch(s -> s.endsWith("/com/auction/client/view/styles/dashboard.css")));
        });
    }

    @Test
    void styleAlertAddsSemanticClassForConfirmation() throws Exception {
        runOnFxThread(() -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            DialogStyleUtil.styleAlert(alert);
            assertTrue(alert.getDialogPane().getStyleClass().contains("alert-confirmation"));
        });
    }

    @Test
    void styleDialogSceneAddsDashboardStylesheet() throws Exception {
        runOnFxThread(() -> {
            Scene scene = new Scene(new VBox());
            DialogStyleUtil.styleDialogScene(scene);
            assertTrue(scene.getStylesheets().stream()
                    .anyMatch(s -> s.endsWith("/com/auction/client/view/styles/dashboard.css")));
        });
    }

    @Test
    void styleAlertSupportsAllUsedTypes() throws Exception {
        runOnFxThread(() -> {
            DialogStyleUtil.styleAlert(new Alert(Alert.AlertType.INFORMATION));
            DialogStyleUtil.styleAlert(new Alert(Alert.AlertType.ERROR));
            DialogStyleUtil.styleAlert(new Alert(Alert.AlertType.WARNING));
            DialogStyleUtil.styleAlert(new Alert(Alert.AlertType.CONFIRMATION));
        });
    }

    private static void runOnFxThread(FxTask task) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                error[0] = t;
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
        if (error[0] instanceof Exception exception) {
            throw exception;
        }
        if (error[0] instanceof Error err) {
            throw err;
        }
        if (error[0] != null) {
            throw new RuntimeException(error[0]);
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }
}
