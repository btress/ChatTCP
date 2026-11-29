package org.example.ungdungchat.client.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.ui.ThemeManager;
import org.example.ungdungchat.shared.model.User;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller điều khiển màn hình Đăng nhập & Đăng ký tài khoản.
 *
 * <p>Quản lý form xác thực, thiết lập socket tới TCPServer và mở màn hình Chat chính.</p>
 *
 * @author Senior JavaFX Developer
 */
public class LoginController {
    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());

    @FXML private Button btnTabLogin;
    @FXML private Button btnTabRegister;
    @FXML private VBox formLogin;
    @FXML private VBox formRegister;

    // Login fields
    @FXML private TextField txtLoginIdentifier;
    @FXML private PasswordField txtLoginPassword;
    @FXML private TextField txtHost;
    @FXML private TextField txtPort;
    @FXML private Button btnLogin;

    // Register fields
    @FXML private TextField txtRegUsername;
    @FXML private TextField txtRegDisplayName;
    @FXML private TextField txtRegEmail;
    @FXML private PasswordField txtRegPassword;
    @FXML private PasswordField txtRegConfirmPassword;
    @FXML private Button btnRegister;

    @FXML private Label lblStatus;

    private ChatClient client;

    @FXML
    public void initialize() {
        onSwitchToLogin();
    }

    /** Chuyển sang tab Đăng nhập */
    @FXML
    protected void onSwitchToLogin() {
        formLogin.setVisible(true);
        formLogin.setManaged(true);
        formRegister.setVisible(false);
        formRegister.setManaged(false);

        btnTabLogin.getStyleClass().removeAll("tab-active");
        btnTabRegister.getStyleClass().removeAll("tab-active");
        btnTabLogin.getStyleClass().add("tab-active");
        lblStatus.setText("");
    }

    /** Chuyển sang tab Đăng ký */
    @FXML
    protected void onSwitchToRegister() {
        formLogin.setVisible(false);
        formLogin.setManaged(false);
        formRegister.setVisible(true);
        formRegister.setManaged(true);

        btnTabLogin.getStyleClass().removeAll("tab-active");
        btnTabRegister.getStyleClass().removeAll("tab-active");
        btnTabRegister.getStyleClass().add("tab-active");
        lblStatus.setText("");
    }

    private boolean ensureConnected() {
        if (client != null && client.isConnected()) {
            return true;
        }

        String host = txtHost != null ? txtHost.getText().trim() : "localhost";
        if (host.isEmpty()) host = "localhost";

        int port = 8888;
        if (txtPort != null && !txtPort.getText().trim().isEmpty()) {
            try {
                port = Integer.parseInt(txtPort.getText().trim());
            } catch (NumberFormatException e) {
                showError("Cổng kết nối (Port) không hợp lệ.");
                return false;
            }
        }

        try {
            client = new ChatClient(host, port);
            client.connect();
            return true;
        } catch (IOException e) {
            showError("Không thể kết nối đến máy chủ: " + e.getMessage());
            return false;
        }
    }

    /** Xử lý sự kiện nhấn nút Đăng nhập */
    @FXML
    protected void onLogin() {
        String identifier = txtLoginIdentifier.getText().trim();
        String password = txtLoginPassword.getText();

        if (identifier.isEmpty() || password.isEmpty()) {
            showError("Vui lòng nhập tài khoản và mật khẩu.");
            return;
        }

        btnLogin.setDisable(true);
        lblStatus.getStyleClass().removeAll("status-error", "status-success");
        lblStatus.getStyleClass().add("status-info");
        lblStatus.setText("Đang đăng nhập...");

        new Thread(() -> {
            if (!ensureConnected()) {
                Platform.runLater(() -> btnLogin.setDisable(false));
                return;
            }

            client.login(identifier, password)
                    .thenAccept(user -> Platform.runLater(() -> openMainMessenger(user)))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            btnLogin.setDisable(false);
                            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                            showError("Đăng nhập thất bại: " + cause.getMessage());
                        });
                        return null;
                    });
        }, "login-worker-thread").start();
    }

    /** Xử lý sự kiện nhấn nút Đăng ký */
    @FXML
    protected void onRegister() {
        String username = txtRegUsername.getText().trim();
        String displayName = txtRegDisplayName.getText().trim();
        String email = txtRegEmail.getText().trim();
        String password = txtRegPassword.getText();
        String confirmPassword = txtRegConfirmPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Vui lòng điền đầy đủ tên đăng nhập và mật khẩu.");
            return;
        }
        if (username.length() < 3) {
            showError("Tên đăng nhập phải từ 3 ký tự trở lên.");
            return;
        }
        if (password.length() < 6) {
            showError("Mật khẩu phải từ 6 ký tự trở lên.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            showError("Mật khẩu xác nhận không trùng khớp.");
            return;
        }

        btnRegister.setDisable(true);
        lblStatus.getStyleClass().removeAll("status-error", "status-success");
        lblStatus.getStyleClass().add("status-info");
        lblStatus.setText("Đang tạo tài khoản...");

        new Thread(() -> {
            if (!ensureConnected()) {
                Platform.runLater(() -> btnRegister.setDisable(false));
                return;
            }

            client.register(username, email, password, displayName)
                    .thenAccept(packet -> Platform.runLater(() -> {
                        btnRegister.setDisable(false);
                        if (packet.isOk()) {
                            showSuccess("Đăng ký thành công! Hãy đăng nhập ngay.");
                            txtLoginIdentifier.setText(username);
                            txtLoginPassword.setText(password);
                            onSwitchToLogin();
                        } else {
                            showError(packet.getMessage());
                        }
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            btnRegister.setDisable(false);
                            showError("Đăng ký thất bại: " + ex.getMessage());
                        });
                        return null;
                    });
        }, "register-worker-thread").start();
    }

    private void openMainMessenger(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/ungdungchat/client/fxml/chat-view.fxml"));
            if (loader.getLocation() == null) {
                loader = new FXMLLoader(getClass().getResource("/org/example/ungdungchat/chat-view.fxml"));
            }
            Scene scene = new Scene(loader.load());
            ThemeManager.applyTheme(scene);

            ChatController controller = loader.getController();
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            controller.init(client, stage);

            stage.setScene(scene);
            stage.setTitle("Messenger Desktop - " + user.getDisplayName());
            stage.setMinWidth(960);
            stage.setMinHeight(640);
            stage.centerOnScreen();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Lỗi nạp giao diện chính chat: {0}", e.getMessage());
            showError("Lỗi nạp giao diện chính: " + e.getMessage());
            btnLogin.setDisable(false);
        }
    }

    private void showError(String msg) {
        lblStatus.getStyleClass().removeAll("status-info", "status-success");
        lblStatus.getStyleClass().add("status-error");
        lblStatus.setText(msg);
    }

    private void showSuccess(String msg) {
        lblStatus.getStyleClass().removeAll("status-info", "status-error");
        lblStatus.getStyleClass().add("status-success");
        lblStatus.setText(msg);
    }
}
