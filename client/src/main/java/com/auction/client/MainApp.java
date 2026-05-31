package com.auction.client;

import com.auction.model.Item;
import com.auction.model.User;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainApp extends Application {

    public static final int WIDTH = 800;
    public static final int HEIGHT = 500;

    // Client Global - truy cập từ mọi Controller thông qua MainApp.getGlobalClient()
    private static Client globalClient;
    private static User currentUser;
    private static final Map<Long, Item> CREATED_ITEMS = new LinkedHashMap<>();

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
        com.auction.client.ui.DialogStyleUtil.enableWindowsDarkMode(stage);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    @Override
    public void stop() {
        disconnectCurrentClient();
    }

    public static void main(String[] args) {
        launch();
    }

    public static Client getGlobalClient() {
        return globalClient;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static void cacheItem(Item item) {
        if (item != null && item.getId() != null) {
            CREATED_ITEMS.put(item.getId(), item);
        }
    }

    public static void replaceCachedItems(Collection<Item> items) {
        CREATED_ITEMS.clear();
        if (items != null) {
            for (Item item : items) {
                cacheItem(item);
            }
        }
    }

    public static Item getCachedItem(Long id) {
        return CREATED_ITEMS.get(id);
    }

    public static Collection<Item> getCachedItems() {
        return CREATED_ITEMS.values();
    }

    public static void disconnectCurrentClient() {
        if (globalClient != null) {
            globalClient.close();
            globalClient = null;
        }
    }

    public static void resetClientSession() {
        disconnectCurrentClient();
        globalClient = new Client();
        currentUser = null;
        CREATED_ITEMS.clear();
    }
}
