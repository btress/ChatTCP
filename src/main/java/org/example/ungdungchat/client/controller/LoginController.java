/*
 * From Uiverse.io by andrew-demchenk0 - https://uiverse.io/andrew-demchenk0/afraid-cougar-9
 * MIT License, Copyright (c) andrew-demchenk0 (A)
 */
package org.example.ungdungchat.client.controller;

import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.client.ui.AppDialog;
import org.example.ungdungchat.client.ui.ThemeManager;
import org.example.ungdungchat.client.ui.TorchToggle;
import org.example.ungdungchat.shared.model.User;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;

/**
 * Controller điều khiển màn hình Đăng nhập & Đăng ký tài khoản.
 * Tích hợp giao diện Neo-brutalist Flip Card (Uiverse afraid-cougar-9)
 * cùng TorchToggle chuyển đổi theme sáng/tối.
 */
public class LoginController {
    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());
    private static final String PREF_REMEMBER_IDENTIFIER = "remember_identifier";

    private static final String SVG_EYE = "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z";
    private static final String SVG_EYE_OFF = "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.44-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2zm4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z";

    // Legacy tab buttons preserved
    @FXML private Button btnTabLogin;
    @FXML private Button btnTabRegister;

    // Top Slider Switch
    @FXML private Label lblSwitchLogin;
    @FXML private Label lblSwitchRegister;
    @FXML private StackPane paneSliderTrack;
    @FXML private Region knobSlider;

    // 3D Flip Card Container & Faces
    @FXML private StackPane flipCardContainer;
    @FXML private VBox formLogin;
    @FXML private VBox formRegister;

    // Theme Switch
    @FXML private TorchToggle torchToggle;

    // Server Config
    @FXML private TextField txtHost;
    @FXML private TextField txtPort;

    // Login fields
    @FXML private TextField txtLoginIdentifier;
    @FXML private PasswordField txtLoginPassword;
    @FXML private TextField txtLoginPasswordPlain;
    @FXML private Button btnTogglePassword;
    @FXML private SVGPath svgEyeIcon;
    @FXML private CheckBox chkRememberMe;
    @FXML private Hyperlink linkForgotPassword;
    @FXML private Button btnLogin;

    // Register fields
    @FXML private TextField txtRegUsername;
    @FXML private TextField txtRegDisplayName;
    @FXML private TextField txtRegEmail;
    @FXML private PasswordField txtRegPassword;
    @FXML private PasswordField txtRegConfirmPassword;
    @FXML private Button btnRegister;

    @FXML private Label lblStatus;

    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
    private ChatClient client;
    private boolean isRegisterSide = false;
    private boolean isAnimating = false;
    private boolean passwordVisible = false;

    @FXML
    public void initialize() {
        // Theme switch wire-up
        if (torchToggle != null) {
            torchToggle.setSelected(!ThemeManager.isDarkMode());
            torchToggle.selectedProperty().addListener((obs, oldVal, newVal) -> {
                boolean isDark = !newVal;
                if (isDark != ThemeManager.isDarkMode()) {
                    Scene sc = lblStatus != null && lblStatus.getScene() != null
                            ? lblStatus.getScene()
                            : torchToggle.getScene();
                    ThemeManager.setDarkMode(isDark, sc);
                }
            });
        }

        // Show/hide password synchronization
        if (txtLoginPassword != null && txtLoginPasswordPlain != null) {
            txtLoginPassword.textProperty().addListener((obs, oldV, newV) -> {
                if (!passwordVisible && !newV.equals(txtLoginPasswordPlain.getText())) {
                    txtLoginPasswordPlain.setText(newV);
                }
            });
            txtLoginPasswordPlain.textProperty().addListener((obs, oldV, newV) -> {
                if (passwordVisible && !newV.equals(txtLoginPassword.getText())) {
                    txtLoginPassword.setText(newV);
                }
            });
        }

        // Remember Me: Only store identifier
        String savedId = prefs.get(PREF_REMEMBER_IDENTIFIER, "");
        if (!savedId.isBlank() && txtLoginIdentifier != null) {
            txtLoginIdentifier.setText(savedId);
            if (chkRememberMe != null) chkRememberMe.setSelected(true);
        }

        // Ensure initially on Login face
        if (formLogin != null) {
            formLogin.setVisible(true);
            formLogin.setManaged(true);
            formLogin.setRotate(0);
        }
        if (formRegister != null) {
            formRegister.setVisible(false);
            formRegister.setManaged(false);
            formRegister.setRotate(0);
        }
    }

    /** Chuyển đổi qua lại giữa Login và Register khi bấm thanh trượt */
    @FXML
    protected void onToggleCard() {
        flipCard(!isRegisterSide);
    }

    /** Chuyển sang tab Đăng nhập */
    @FXML
    protected void onSwitchToLogin() {
        flipCard(false);
    }

    /** Chuyển sang tab Đăng ký */
    @FXML
    protected void onSwitchToRegister() {
        flipCard(true);
    }

    private void flipCard(boolean toRegister) {
        if (isRegisterSide == toRegister || isAnimating) return;
        isAnimating = true;
        isRegisterSide = toRegister;

        // Animate Knob translateX (0 -> 30)
        double targetX = toRegister ? 30.0 : 0.0;
        if (knobSlider != null) {
            TranslateTransition tt = new TranslateTransition(Duration.millis(300), knobSlider);
            tt.setToX(targetX);
            tt.play();
        }

        if (paneSliderTrack != null) {
            if (toRegister) {
                if (!paneSliderTrack.getStyleClass().contains("track-active")) {
                    paneSliderTrack.getStyleClass().add("track-active");
                }
            } else {
                paneSliderTrack.getStyleClass().remove("track-active");
            }
        }

        if (lblSwitchLogin != null && lblSwitchRegister != null) {
            if (toRegister) {
                lblSwitchLogin.getStyleClass().remove("card-side-active");
                if (!lblSwitchRegister.getStyleClass().contains("card-side-active")) {
                    lblSwitchRegister.getStyleClass().add("card-side-active");
                }
            } else {
                lblSwitchRegister.getStyleClass().remove("card-side-active");
                if (!lblSwitchLogin.getStyleClass().contains("card-side-active")) {
                    lblSwitchLogin.getStyleClass().add("card-side-active");
                }
            }
        }

        // 3D Flip Card Transition
        VBox outgoing = toRegister ? formLogin : formRegister;
        VBox incoming = toRegister ? formRegister : formLogin;

        if (outgoing == null || incoming == null) {
            isAnimating = false;
            return;
        }

        RotateTransition rotOut = new RotateTransition(Duration.millis(380), outgoing);
        rotOut.setAxis(Rotate.Y_AXIS);
        rotOut.setFromAngle(0);
        rotOut.setToAngle(90);
        rotOut.setInterpolator(Interpolator.EASE_IN);

        RotateTransition rotIn = new RotateTransition(Duration.millis(380), incoming);
        rotIn.setAxis(Rotate.Y_AXIS);
        rotIn.setFromAngle(-90);
        rotIn.setToAngle(0);
        rotIn.setInterpolator(Interpolator.EASE_OUT);

        rotOut.setOnFinished(e -> {
            outgoing.setVisible(false);
            outgoing.setManaged(false);
            outgoing.setRotate(0);

            incoming.setVisible(true);
            incoming.setManaged(true);
            incoming.setRotate(-90);
            rotIn.play();
        });

        rotIn.setOnFinished(e -> {
            isAnimating = false;
            incoming.setRotate(0);
        });

        rotOut.play();
        if (lblStatus != null) lblStatus.setText("");
    }

    /** Hiện / ẩn mật khẩu bằng nút mắt */
    @FXML
    protected void onTogglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            txtLoginPasswordPlain.setText(txtLoginPassword.getText());
            txtLoginPassword.setVisible(false);
            txtLoginPassword.setManaged(false);
            txtLoginPasswordPlain.setVisible(true);
            txtLoginPasswordPlain.setManaged(true);
            txtLoginPasswordPlain.requestFocus();
            txtLoginPasswordPlain.positionCaret(txtLoginPasswordPlain.getText().length());
            if (svgEyeIcon != null) svgEyeIcon.setContent(SVG_EYE_OFF);
        } else {
            txtLoginPassword.setText(txtLoginPasswordPlain.getText());
            txtLoginPasswordPlain.setVisible(false);
            txtLoginPasswordPlain.setManaged(false);
            txtLoginPassword.setVisible(true);
            txtLoginPassword.setManaged(true);
            txtLoginPassword.requestFocus();
            txtLoginPassword.positionCaret(txtLoginPassword.getText().length());
            if (svgEyeIcon != null) svgEyeIcon.setContent(SVG_EYE);
        }
    }

    /** Mở hộp thoại Quên mật khẩu */
    @FXML
    protected void onForgotPassword() {
        AppDialog.showForgotPasswordDialog((user, email, newPass) -> {
            lblStatus.getStyleClass().removeAll("status-error", "status-success");
            lblStatus.getStyleClass().add("status-info");
            lblStatus.setText("Đang xử lý đặt lại mật khẩu...");

            new Thread(() -> {
                if (!ensureConnected()) return;
                client.resetPassword(user, email, newPass)
                        .thenAccept(packet -> Platform.runLater(() -> {
                            if (packet.isOk()) {
                                showSuccess(packet.getMessage() != null ? packet.getMessage() : "Đặt lại mật khẩu thành công!");
                                txtLoginIdentifier.setText(user);
                                txtLoginPassword.setText(newPass);
                                txtLoginPasswordPlain.setText(newPass);
                                flipCard(false);
                            } else {
                                showError(packet.getMessage());
                            }
                        }))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> showError("Lỗi đặt lại mật khẩu: " + ex.getMessage()));
                            return null;
                        });
            }, "reset-password-worker").start();
        });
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
        String password = passwordVisible ? txtLoginPasswordPlain.getText() : txtLoginPassword.getText();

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
                    .thenAccept(user -> Platform.runLater(() -> {
                        // Remember Me processing: only save identifier
                        if (chkRememberMe != null && chkRememberMe.isSelected()) {
                            prefs.put(PREF_REMEMBER_IDENTIFIER, identifier);
                        } else {
                            prefs.remove(PREF_REMEMBER_IDENTIFIER);
                        }
                        openMainMessenger(user);
                    }))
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
        // Email is now REQUIRED and validated
        if (email.isEmpty()) {
            showError("Địa chỉ Email là bắt buộc để đăng ký.");
            return;
        }
        if (!email.contains("@") || !email.contains(".")) {
            showError("Địa chỉ Email không đúng định dạng (ví dụ: name@domain.com).");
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
                            txtLoginPasswordPlain.setText(password);
                            flipCard(false);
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
