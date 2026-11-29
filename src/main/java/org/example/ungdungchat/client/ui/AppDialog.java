package org.example.ungdungchat.client.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Optional;

/**
 * Hộp thoại Custom hiện đại (AppDialog) thay thế hoàn toàn Alert/TextInputDialog mặc định.
 *
 * <p>Được bo góc 12px, có đổ bóng nhẹ, màu sắc tự động đồng bộ theo ThemeManager sáng/tối.</p>
 *
 * @author Senior JavaFX Developer
 */
public class AppDialog {

    private AppDialog() {}

    /** Hiển thị hộp thoại thông báo thông thường */
    public static void showInfo(String title, String message) {
        showCustomAlert(title, message, false);
    }

    /** Hiển thị hộp thoại cảnh báo lỗi */
    public static void showError(String title, String message) {
        showCustomAlert(title, message, true);
    }

    private static void showCustomAlert(String title, String message, boolean isError) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle(title);

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: "
                + (isError ? "-color-danger" : "-color-text") + ";");

        Label msgLabel = new Label(message);
        msgLabel.setWrapText(true);
        msgLabel.setMaxWidth(380);
        msgLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: -color-text;");

        HBox buttonBar = new HBox(12);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnOk = new Button("Đồng ý");
        btnOk.getStyleClass().addAll("btn-primary");
        btnOk.setOnAction(e -> dialog.close());
        buttonBar.getChildren().add(btnOk);

        root.getChildren().addAll(titleLabel, msgLabel, buttonBar);

        Scene scene = new Scene(root, 420, Region.USE_COMPUTED_SIZE);
        scene.getStylesheets().add(AppDialog.class.getResource("/org/example/ungdungchat/client/css/base.css") != null
                ? AppDialog.class.getResource("/org/example/ungdungchat/client/css/base.css").toExternalForm()
                : AppDialog.class.getResource("/org/example/ungdungchat/style.css").toExternalForm());
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }

    /** Hiển thị hộp thoại xác nhận Có / Không */
    public static boolean showConfirm(String title, String message) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle(title);

        final boolean[] result = {false};

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        Label msgLabel = new Label(message);
        msgLabel.setWrapText(true);
        msgLabel.setMaxWidth(380);
        msgLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: -color-text;");

        HBox buttonBar = new HBox(12);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancel = new Button("Huỷ");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> {
            result[0] = false;
            dialog.close();
        });

        Button btnConfirm = new Button("Xác nhận");
        btnConfirm.getStyleClass().add("btn-primary");
        btnConfirm.setOnAction(e -> {
            result[0] = true;
            dialog.close();
        });

        buttonBar.getChildren().addAll(btnCancel, btnConfirm);
        root.getChildren().addAll(titleLabel, msgLabel, buttonBar);

        Scene scene = new Scene(root, 420, Region.USE_COMPUTED_SIZE);
        String css = AppDialog.class.getResource("/org/example/ungdungchat/client/css/base.css") != null
                ? AppDialog.class.getResource("/org/example/ungdungchat/client/css/base.css").toExternalForm()
                : AppDialog.class.getResource("/org/example/ungdungchat/style.css").toExternalForm();
        scene.getStylesheets().add(css);
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();

        return result[0];
    }

    /** Hiển thị hộp thoại nhập dữ liệu văn bản (thay TextInputDialog) */
    public static Optional<String> showTextInput(String title, String promptText, String defaultValue) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle(title);

        final String[] result = {null};

        VBox root = new VBox(14);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        TextField inputField = new TextField(defaultValue != null ? defaultValue : "");
        inputField.setPromptText(promptText);
        inputField.getStyleClass().add("txt-dialog-input");

        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancel = new Button("Huỷ");
        btnCancel.getStyleClass().add("btn-secondary");
        btnCancel.setOnAction(e -> dialog.close());

        Button btnOk = new Button("Đồng ý");
        btnOk.getStyleClass().add("btn-primary");
        btnOk.setOnAction(e -> {
            result[0] = inputField.getText().trim();
            dialog.close();
        });

        inputField.setOnAction(e -> btnOk.fire());

        buttonBar.getChildren().addAll(btnCancel, btnOk);
        root.getChildren().addAll(titleLabel, inputField, buttonBar);

        Scene scene = new Scene(root, 380, Region.USE_COMPUTED_SIZE);
        String css = AppDialog.class.getResource("/org/example/ungdungchat/client/css/base.css") != null
                ? AppDialog.class.getResource("/org/example/ungdungchat/client/css/base.css").toExternalForm()
                : AppDialog.class.getResource("/org/example/ungdungchat/style.css").toExternalForm();
        scene.getStylesheets().add(css);
        ThemeManager.applyTheme(scene);

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();

        return Optional.ofNullable(result[0]);
    }
}
