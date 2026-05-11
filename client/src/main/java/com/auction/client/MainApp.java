package com.auction.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    public static final int WIDTH = 800;
    public static final int HEIGHT = 500;

    // Client Global - truy cập từ mọi Controller thông qua MainApp.getGlobalClient()
    private static Client globalClient;

    @Override
    public void start(Stage stage) throws Exception {
        // Khởi tạo kết nối Socket
        globalClient = new Client();

        // Kiểm tra kết nối
        if (!globalClient.isConnected()) {
            System.err.println("WARNING: Client không thể kết nối đến Server!");
            System.err.println("Vui lòng khởi động Server trước khi chạy Client.");
            System.err.println("Server cần chạy trên port " + com.auction.util.AppConstant.SERVER_PORT);
        }

        // Lưu ý: Đường dẫn phải khớp với tên file fxml bạn tạo ở Bước 1
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("/com/auction/client/view/login-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), WIDTH, HEIGHT);
        stage.setTitle("Auction System - Login");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }

    public static Client getGlobalClient() {
        return globalClient;
    }
}