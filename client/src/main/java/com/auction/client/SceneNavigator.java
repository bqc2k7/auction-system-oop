package com.auction.client;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class SceneNavigator {

    private SceneNavigator() {
    }

    public static void switchScenePreserveWindowState(Stage stage, Parent root, String title) {
        double x = stage.getX();
        double y = stage.getY();
        double width = stage.getWidth();
        double height = stage.getHeight();
        boolean maximized = stage.isMaximized();
        boolean fullScreen = stage.isFullScreen();

        stage.setScene(new Scene(root));
        stage.setTitle(title);

        stage.setX(x);
        stage.setY(y);
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setMaximized(maximized);
        stage.setFullScreen(fullScreen);
        stage.show();
    }
}
