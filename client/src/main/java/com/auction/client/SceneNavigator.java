package com.auction.client;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class SceneNavigator {

    private SceneNavigator() {
    }

    public static void switchScenePreserveWindowState(Stage stage, Parent root, String title) {
        stage.setTitle(title);
        com.auction.client.ui.DialogStyleUtil.enableWindowsDarkMode(stage);
        Scene scene = stage.getScene();
        if (scene != null) {
            scene.setRoot(root);
        } else {
            stage.setScene(new Scene(root));
        }
        stage.show();
    }
}
