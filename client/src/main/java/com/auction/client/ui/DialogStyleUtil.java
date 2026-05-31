package com.auction.client.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public final class DialogStyleUtil {

    private static final String DASHBOARD_CSS = "/com/auction/client/view/styles/dashboard.css";
    private static final int DWM_DARK_MODE_NEW = 20;
    private static final int DWM_DARK_MODE_OLD = 19;
    private static final int DWM_VAL_SIZE = 4;
    private static final int DWM_TRUE = 1;

    private DialogStyleUtil() {
    }

    public static void styleDialogScene(Scene scene) {
        if (scene == null) {
            return;
        }
        String stylesheet = DialogStyleUtil.class.getResource(DASHBOARD_CSS).toExternalForm();
        if (!scene.getStylesheets().contains(stylesheet)) {
            scene.getStylesheets().add(stylesheet);
        }
    }

    public static void styleAlert(Alert alert) {
        if (alert == null) {
            return;
        }
        // Remove native OS title bar and border
        alert.initStyle(StageStyle.TRANSPARENT);

        DialogPane pane = alert.getDialogPane();
        addStylesheet(pane);
        addSemanticClass(pane, alert.getAlertType());

        // Make the container scene background transparent to support rounded corners
        if (pane.getScene() != null) {
            pane.getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
        }
    }

    public static void styleDialog(Dialog<?> dialog) {
        if (dialog == null) {
            return;
        }
        // Remove native OS title bar and border
        dialog.initStyle(StageStyle.TRANSPARENT);

        DialogPane pane = dialog.getDialogPane();
        addStylesheet(pane);

        // Make the container scene background transparent to support rounded corners
        if (pane.getScene() != null) {
            pane.getScene().setFill(javafx.scene.paint.Color.TRANSPARENT);
        }
    }

    /**
     * Configures a custom stage (used for custom dialogs like Create Item / Create Auction)
     * to have a transparent undecorated window styled with the dark theme and support window dragging.
     */
    public static void configureCustomDialogStage(Stage stage, Scene scene, Parent root) {
        if (stage == null || scene == null) {
            return;
        }

        // Remove native OS title bar and border
        stage.initStyle(StageStyle.TRANSPARENT);
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);

        // Apply custom stylesheet
        styleDialogScene(scene);

        // Make the undecorated window draggable
        final double[] xOffset = new double[1];
        final double[] yOffset = new double[1];
        root.setOnMousePressed(event -> {
            xOffset[0] = event.getSceneX();
            yOffset[0] = event.getSceneY();
        });
        root.setOnMouseDragged(event -> {
            stage.setX(event.getScreenX() - xOffset[0]);
            stage.setY(event.getScreenY() - yOffset[0]);
        });
    }

    /**
     * Attempts to enable native Windows immersive dark mode on the stage's title bar.
     * This will make the native white title bar dark to match the application's dark theme.
     */
    public static void enableWindowsDarkMode(Stage stage) {
        if (stage == null) {
            return;
        }

        String os = System.getProperty("os.name").toLowerCase();
        if (!os.contains("win")) {
            return;
        }

        if (stage.isShowing()) {
            applyWindowsDarkModeNative(stage);
        } else {
            stage.showingProperty().addListener((obs, oldVal, newVal) -> {
                if (Boolean.TRUE.equals(newVal)) {
                    javafx.application.Platform.runLater(() -> applyWindowsDarkModeNative(stage));
                }
            });
        }
    }

    private static void applyWindowsDarkModeNative(Stage stage) {
        try {
            String title = stage.getTitle();
            if (title == null || title.isEmpty()) {
                return;
            }

            com.sun.jna.platform.win32.WinDef.HWND hwnd =
                    com.sun.jna.platform.win32.User32.INSTANCE.FindWindow(null, title);
            if (hwnd != null) {
                com.sun.jna.ptr.IntByReference pvAttribute = new com.sun.jna.ptr.IntByReference(DWM_TRUE);
                Dwm.INSTANCE.dwmSetWindowAttribute(hwnd, DWM_DARK_MODE_NEW, pvAttribute, DWM_VAL_SIZE);
                Dwm.INSTANCE.dwmSetWindowAttribute(hwnd, DWM_DARK_MODE_OLD, pvAttribute, DWM_VAL_SIZE);
            }
        } catch (Throwable t) {
            System.err.println("INFO: Could not apply native Windows dark mode: " + t.getMessage());
        }
    }

    private interface Dwm extends com.sun.jna.Library {
        java.util.Map<String, ?> OPTIONS = java.util.Collections.singletonMap(
            com.sun.jna.Library.OPTION_FUNCTION_MAPPER,
            (com.sun.jna.FunctionMapper) (library, method) -> {
                if ("dwmSetWindowAttribute".equals(method.getName())) {
                    return "DwmSetWindowAttribute";
                }
                return method.getName();
            }
        );

        Dwm INSTANCE = com.sun.jna.Native.load("dwmapi", Dwm.class, OPTIONS);

        int dwmSetWindowAttribute(
            com.sun.jna.platform.win32.WinDef.HWND hwnd,
            int dwAttribute,
            com.sun.jna.ptr.IntByReference pvAttribute,
            int cbAttribute
        );
    }

    private static void addStylesheet(DialogPane pane) {
        String stylesheet = DialogStyleUtil.class.getResource(DASHBOARD_CSS).toExternalForm();
        if (!pane.getStylesheets().contains(stylesheet)) {
            pane.getStylesheets().add(stylesheet);
        }
    }

    private static void addSemanticClass(DialogPane pane, Alert.AlertType alertType) {
        pane.getStyleClass().removeAll("alert-info", "alert-warning", "alert-error", "alert-confirmation");
        switch (alertType) {
            case INFORMATION -> pane.getStyleClass().add("alert-info");
            case WARNING -> pane.getStyleClass().add("alert-warning");
            case ERROR -> pane.getStyleClass().add("alert-error");
            case CONFIRMATION -> pane.getStyleClass().add("alert-confirmation");
            default -> {
            }
        }
    }
}
