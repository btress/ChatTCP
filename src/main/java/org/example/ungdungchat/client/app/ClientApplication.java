package org.example.ungdungchat.client.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Ứng dụng chính Messenger Desktop Client.
 *
 * <p>Khởi chạy giao diện đăng nhập và thiết lập kích thước cửa sổ chuẩn.</p>
 *
 * @author Senior JavaFX Developer
 */
public class ClientApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(ClientApplication.class.getResource("/org/example/ungdungchat/client/fxml/login-view.fxml"));
        // Dự phòng nếu fxml nằm ở đường dẫn gốc
        if (fxmlLoader.getLocation() == null) {
            fxmlLoader = new FXMLLoader(ClientApplication.class.getResource("/org/example/ungdungchat/hello-view.fxml"));
        }
        Scene scene = new Scene(fxmlLoader.load(), 560, 680);
        org.example.ungdungchat.client.ui.ThemeManager.applyTheme(scene);
        stage.setTitle("Messenger Desktop - Đăng nhập");
        stage.setScene(scene);
        stage.setMinWidth(460);
        stage.setMinHeight(580);
        stage.show();
    }

    /** Điểm khởi động ứng dụng JavaFX */
    public static void main(String[] args) {
        launch();
    }
}
