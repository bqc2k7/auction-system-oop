package com.auction.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SceneNavigatorTest {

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
    void switchScenePreserveWindowStateKeepsBounds() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();
            stage.setX(120);
            stage.setY(140);
            stage.setWidth(980);
            stage.setHeight(640);

            Parent root = new Pane();
            SceneNavigator.switchScenePreserveWindowState(stage, root, "New Title");

            assertEquals(120, stage.getX(), 0.0001);
            assertEquals(140, stage.getY(), 0.0001);
            assertEquals(980, stage.getWidth(), 0.0001);
            assertEquals(640, stage.getHeight(), 0.0001);
        });
    }

    @Test
    void switchScenePreserveWindowStateKeepsMaximized() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();
            stage.setX(100);
            stage.setY(100);
            stage.setWidth(900);
            stage.setHeight(600);
            stage.setMaximized(true);

            Parent root = new Pane();
            SceneNavigator.switchScenePreserveWindowState(stage, root, "Dash");

            assertTrue(stage.isMaximized());
        });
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

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }
}
