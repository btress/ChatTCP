package org.example.ungdungchat.client.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.shared.model.User;

import java.io.File;
import java.util.function.Consumer;

/**
 * Hộp thoại hiển thị và chỉnh sửa Hồ sơ cá nhân (Profile Card)
 * Thiết kế chuẩn theo phong cách Messenger & Telegram Desktop:
 * - Header tối màu với nút đóng '✕'
 * - Ảnh bìa ruộng bậc thang thiên nhiên full-width
 * - Avatar tròn lớn xếp chồng overlap viền nổi với icon máy ảnh đổi avatar
 * - Tên hiển thị kèm icon bút chì sửa nhanh
 * - Mục Thông tin cá nhân: Giới tính, Ngày sinh, Điện thoại
 * - Nút '✎ Cập nhật' mở chế độ chỉnh sửa thông tin trực tiếp
 *
 * @author Senior JavaFX Developer
 */
public class ProfileDialog {

    private final Stage stage;
    private final ChatClient client;
    private final Consumer<User> onProfileUpdated;
    private User currentUser;

    private final StackPane contentContainer;
    private double xOffset = 0;
    private double yOffset = 0;

    // Đường dẫn ảnh tạm thời khi chỉnh sửa
    private String selectedAvatarPath = null;
    private String selectedCoverPath = null;

    private ProfileDialog(Stage stage, ChatClient client, Consumer<User> onProfileUpdated) {
        this.stage = stage;
        this.client = client;
        this.onProfileUpdated = onProfileUpdated;
        this.currentUser = client.getCurrentUser();
        this.selectedAvatarPath = currentUser.getAvatarUrl();
        this.selectedCoverPath = currentUser.getCoverUrl();
        this.contentContainer = new StackPane();
    }

    /**
     * Mở hộp thoại thông tin cá nhân.
     *
     * @param client ChatClient hiện tại
     * @param onProfileUpdated Callback khi thông tin cá nhân được cập nhật thành công
     */
    public static void show(ChatClient client, Consumer<User> onProfileUpdated) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);

        ProfileDialog controller = new ProfileDialog(dialog, client, onProfileUpdated);
        controller.initUI();
        dialog.show();
    }

    private void initUI() {
        VBox root = new VBox();
        root.setPrefWidth(430);
        root.setMaxWidth(430);
        root.setStyle("-fx-background-color: #1e232a; -fx-background-radius: 16px; "
                + "-fx-border-color: rgba(255, 255, 255, 0.08); -fx-border-radius: 16px; -fx-border-width: 1px;");

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(0, 0, 0, 0.65));
        shadow.setRadius(24);
        shadow.setOffsetY(8);
        root.setEffect(shadow);

        // Header bar
        HBox header = createHeader();
        root.getChildren().addAll(header, contentContainer);

        // Hiển thị giao diện xem chi tiết mặc định
        showViewMode();

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        stage.setScene(scene);
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 18, 14, 20));
        header.setStyle("-fx-background-color: #1a1e24; -fx-background-radius: 16px 16px 0 0; "
                + "-fx-border-color: transparent transparent rgba(255, 255, 255, 0.06) transparent; -fx-border-width: 0 0 1 0;");

        // Cho phép kéo di chuyển cửa sổ
        header.setOnMousePressed(event -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });
        header.setOnMouseDragged(event -> {
            stage.setX(event.getScreenX() - xOffset);
            stage.setY(event.getScreenY() - yOffset);
        });

        Label lblTitle = new Label("Thông tin tài khoản");
        lblTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ffffff;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnClose = new Button("✕");
        btnClose.setStyle("-fx-background-color: transparent; -fx-text-fill: #a0a6b2; "
                + "-fx-font-size: 16px; -fx-cursor: hand; -fx-padding: 0 4;");
        btnClose.setOnMouseEntered(e -> btnClose.setStyle("-fx-background-color: rgba(255, 255, 255, 0.1); "
                + "-fx-text-fill: #ffffff; -fx-font-size: 16px; -fx-cursor: hand; -fx-background-radius: 6px; -fx-padding: 0 4;"));
        btnClose.setOnMouseExited(e -> btnClose.setStyle("-fx-background-color: transparent; "
                + "-fx-text-fill: #a0a6b2; -fx-font-size: 16px; -fx-cursor: hand; -fx-padding: 0 4;"));
        btnClose.setOnAction(e -> stage.close());

        header.getChildren().addAll(lblTitle, spacer, btnClose);
        return header;
    }

    /**
     * Chế độ Xem (View Mode) giống hệt hình ảnh người dùng cung cấp
     */
    private void showViewMode() {
        contentContainer.getChildren().clear();

        VBox viewRoot = new VBox();
        viewRoot.setStyle("-fx-background-color: #1e232a; -fx-background-radius: 0 0 16px 16px;");

        // 1. Ảnh bìa (Cover Image)
        double coverWidth = 430;
        double coverHeight = 175;
        StackPane coverBox = new StackPane();
        coverBox.setPrefSize(coverWidth, coverHeight);
        coverBox.setMinSize(coverWidth, coverHeight);
        coverBox.setMaxSize(coverWidth, coverHeight);

        ImageView coverView = new ImageView();
        coverView.setFitWidth(coverWidth);
        coverView.setFitHeight(coverHeight);
        coverView.setPreserveRatio(false);

        Image coverImg = loadCoverImage(currentUser.getCoverUrl());
        if (coverImg != null) {
            coverView.setImage(coverImg);
        }

        // Nút đổi ảnh bìa ẩn hiện góc trên phải ảnh bìa
        Button btnChangeCover = new Button("Đổi ảnh bìa");
        btnChangeCover.setStyle("-fx-background-color: rgba(0, 0, 0, 0.6); -fx-text-fill: white; "
                + "-fx-font-size: 11px; -fx-background-radius: 14px; -fx-cursor: hand; -fx-padding: 4 10;");
        btnChangeCover.setOpacity(0.0);
        btnChangeCover.setOnAction(e -> pickCoverImage());
        coverBox.setOnMouseEntered(e -> btnChangeCover.setOpacity(0.95));
        coverBox.setOnMouseExited(e -> btnChangeCover.setOpacity(0.0));
        StackPane.setAlignment(btnChangeCover, Pos.TOP_RIGHT);
        StackPane.setMargin(btnChangeCover, new Insets(10, 12, 0, 0));

        coverBox.getChildren().addAll(coverView, btnChangeCover);

        // 2. Phần Profile Header (Avatar lớn đè overlap + Tên hiển thị + icon bút chì)
        HBox profileRow = new HBox(16);
        profileRow.setAlignment(Pos.CENTER_LEFT);
        profileRow.setPadding(new Insets(-38, 20, 16, 20)); // Margin âm để avatar đè lên ảnh bìa

        // Avatar container
        StackPane avatarContainer = createAvatarNode();

        // Tên hiển thị & bút sửa
        HBox nameBox = new HBox(8);
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setPadding(new Insets(38, 0, 0, 0)); // Căn bằng phần dưới của avatar

        Label lblDisplayName = new Label(currentUser.getDisplayName() != null && !currentUser.getDisplayName().isBlank()
                ? currentUser.getDisplayName() : "Mai Quốc Bảo");
        lblDisplayName.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #ffffff;");

        Button btnEditName = new Button();
        btnEditName.setGraphic(Icons.createIcon(Icons.EDIT));
        btnEditName.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 2;");
        btnEditName.setTooltip(new Tooltip("Chỉnh sửa thông tin"));
        btnEditName.setOnAction(e -> showEditMode());

        nameBox.getChildren().addAll(lblDisplayName, btnEditName);
        profileRow.getChildren().addAll(avatarContainer, nameBox);

        // 3. Đường phân cách mỏng
        Separator separator = new Separator();
        separator.setStyle("-fx-opacity: 0.12; -fx-padding: 0 16 4 16;");

        // 4. Mục "Thông tin cá nhân"
        VBox infoSection = new VBox(12);
        infoSection.setPadding(new Insets(8, 24, 16, 24));

        Label lblSectionTitle = new Label("Thông tin cá nhân");
        lblSectionTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #ffffff;");

        // Hàng Giới tính
        HBox rowGender = createInfoRow("Giới tính", currentUser.getGender() != null ? currentUser.getGender() : "Nam");

        // Hàng Ngày sinh
        HBox rowDob = createInfoRow("Ngày sinh", currentUser.getDateOfBirth() != null ? currentUser.getDateOfBirth() : "07 tháng 12, 2006");

        // Hàng Điện thoại
        HBox rowPhone = createInfoRow("Điện thoại", currentUser.getPhoneNumber() != null ? currentUser.getPhoneNumber() : "+84 785 878 744");

        // Dòng phụ chú thích nhỏ
        Label lblNotice = new Label("Chỉ bạn bè có lưu số của bạn trong danh bạ máy xem được số này");
        lblNotice.setWrapText(true);
        lblNotice.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #858e9d; -fx-line-spacing: 2px; -fx-padding: 4 0 0 0;");

        infoSection.getChildren().addAll(lblSectionTitle, rowGender, rowDob, rowPhone, lblNotice);

        // 5. Nút '✎ Cập nhật' ở dưới cùng
        HBox footerBox = new HBox();
        footerBox.setAlignment(Pos.CENTER);
        footerBox.setPadding(new Insets(8, 24, 20, 24));

        Button btnUpdate = new Button("✎ Cập nhật");
        btnUpdate.setPrefWidth(380);
        btnUpdate.setPrefHeight(42);
        btnUpdate.setStyle("-fx-background-color: #2b313d; -fx-text-fill: #ffffff; "
                + "-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 10px; -fx-cursor: hand;");
        btnUpdate.setOnMouseEntered(e -> btnUpdate.setStyle("-fx-background-color: #384050; -fx-text-fill: #ffffff; "
                + "-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 10px; -fx-cursor: hand;"));
        btnUpdate.setOnMouseExited(e -> btnUpdate.setStyle("-fx-background-color: #2b313d; -fx-text-fill: #ffffff; "
                + "-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 10px; -fx-cursor: hand;"));
        btnUpdate.setOnAction(e -> showEditMode());

        footerBox.getChildren().add(btnUpdate);

        viewRoot.getChildren().addAll(coverBox, profileRow, separator, infoSection, footerBox);
        contentContainer.getChildren().add(viewRoot);
    }

    private StackPane createAvatarNode() {
        double diameter = 86;
        double radius = diameter / 2;

        StackPane container = new StackPane();
        container.setPrefSize(diameter + 6, diameter + 6);
        container.setMinSize(diameter + 6, diameter + 6);
        container.setMaxSize(diameter + 6, diameter + 6);

        // Viền nền màu #1e232a để tách biệt với ảnh bìa
        Circle borderCircle = new Circle(radius + 3);
        borderCircle.setFill(Color.web("#1e232a"));

        // Avatar Image View
        ImageView avatarView = new ImageView();
        avatarView.setFitWidth(diameter);
        avatarView.setFitHeight(diameter);
        avatarView.setPreserveRatio(false);

        Circle clip = new Circle(radius);
        clip.setCenterX(radius);
        clip.setCenterY(radius);
        avatarView.setClip(clip);

        Image avatarImg = loadAvatarImage(currentUser.getAvatarUrl());
        if (avatarImg != null) {
            avatarView.setImage(avatarImg);
        }

        // Nút máy ảnh (Camera) tròn nhỏ ở góc dưới phải
        Button btnCamera = new Button();
        btnCamera.setGraphic(Icons.createIcon(Icons.CAMERA));
        btnCamera.setMinSize(28, 28);
        btnCamera.setPrefSize(28, 28);
        btnCamera.setMaxSize(28, 28);
        btnCamera.setStyle("-fx-background-color: rgba(30, 35, 42, 0.9); -fx-background-radius: 14px; "
                + "-fx-border-color: #1e232a; -fx-border-radius: 14px; -fx-border-width: 1.5px; "
                + "-fx-cursor: hand; -fx-padding: 0;");
        btnCamera.setTooltip(new Tooltip("Đổi ảnh đại diện"));
        btnCamera.setOnAction(e -> pickAvatarImage());

        StackPane.setAlignment(btnCamera, Pos.BOTTOM_RIGHT);

        container.getChildren().addAll(borderCircle, avatarView, btnCamera);
        return container;
    }

    private HBox createInfoRow(String labelText, String valueText) {
        HBox row = new HBox(20);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 0, 2, 0));

        Label lbl = new Label(labelText);
        lbl.setMinWidth(100);
        lbl.setPrefWidth(100);
        lbl.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #8e95a0;");

        Label val = new Label(valueText);
        val.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #ffffff;");

        row.getChildren().addAll(lbl, val);
        return row;
    }

    /**
     * Chế độ Chỉnh sửa (Edit Mode) cho phép sửa Tên, Giới tính, Ngày sinh, Số điện thoại và hình ảnh
     */
    private void showEditMode() {
        contentContainer.getChildren().clear();

        VBox editRoot = new VBox(14);
        editRoot.setPadding(new Insets(16, 24, 20, 24));
        editRoot.setStyle("-fx-background-color: #1e232a; -fx-background-radius: 0 0 16px 16px;");

        Label lblHeader = new Label("Chỉnh sửa thông tin cá nhân");
        lblHeader.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #ffffff;");

        // 1. Tên hiển thị
        VBox fieldName = new VBox(5);
        Label lblName = new Label("Tên hiển thị");
        lblName.setStyle("-fx-font-size: 12px; -fx-text-fill: #8e95a0;");
        TextField txtDisplayName = new TextField(currentUser.getDisplayName());
        txtDisplayName.setStyle("-fx-background-color: #272d36; -fx-text-fill: white; -fx-font-size: 13.5px; "
                + "-fx-padding: 8 12; -fx-background-radius: 8px; -fx-border-color: rgba(255,255,255,0.1); -fx-border-radius: 8px;");
        fieldName.getChildren().addAll(lblName, txtDisplayName);

        // 2. Giới tính
        VBox fieldGender = new VBox(5);
        Label lblGender = new Label("Giới tính");
        lblGender.setStyle("-fx-font-size: 12px; -fx-text-fill: #8e95a0;");
        ComboBox<String> cbGender = new ComboBox<>();
        cbGender.getItems().addAll("Nam", "Nữ", "Khác");
        cbGender.setValue(currentUser.getGender() != null ? currentUser.getGender() : "Nam");
        cbGender.setMaxWidth(Double.MAX_VALUE);
        cbGender.setStyle("-fx-background-color: #272d36; -fx-font-size: 13.5px; -fx-background-radius: 8px;");
        fieldGender.getChildren().addAll(lblGender, cbGender);

        // 3. Ngày sinh
        VBox fieldDob = new VBox(5);
        Label lblDob = new Label("Ngày sinh");
        lblDob.setStyle("-fx-font-size: 12px; -fx-text-fill: #8e95a0;");
        TextField txtDob = new TextField(currentUser.getDateOfBirth() != null ? currentUser.getDateOfBirth() : "07 tháng 12, 2006");
        txtDob.setPromptText("Ví dụ: 07 tháng 12, 2006 hoặc 07/12/2006");
        txtDob.setStyle("-fx-background-color: #272d36; -fx-text-fill: white; -fx-font-size: 13.5px; "
                + "-fx-padding: 8 12; -fx-background-radius: 8px; -fx-border-color: rgba(255,255,255,0.1); -fx-border-radius: 8px;");
        fieldDob.getChildren().addAll(lblDob, txtDob);

        // 4. Số điện thoại
        VBox fieldPhone = new VBox(5);
        Label lblPhone = new Label("Số điện thoại");
        lblPhone.setStyle("-fx-font-size: 12px; -fx-text-fill: #8e95a0;");
        TextField txtPhone = new TextField(currentUser.getPhoneNumber() != null ? currentUser.getPhoneNumber() : "+84 785 878 744");
        txtPhone.setPromptText("Ví dụ: +84 785 878 744");
        txtPhone.setStyle("-fx-background-color: #272d36; -fx-text-fill: white; -fx-font-size: 13.5px; "
                + "-fx-padding: 8 12; -fx-background-radius: 8px; -fx-border-color: rgba(255,255,255,0.1); -fx-border-radius: 8px;");
        fieldPhone.getChildren().addAll(lblPhone, txtPhone);

        // 5. Chọn ảnh đại diện & ảnh bìa
        HBox imageButtons = new HBox(12);
        Button btnPickAvatar = new Button("📷 Chọn ảnh đại diện");
        btnPickAvatar.setStyle("-fx-background-color: #272d36; -fx-text-fill: white; -fx-font-size: 12px; "
                + "-fx-background-radius: 8px; -fx-cursor: hand; -fx-padding: 6 12;");
        btnPickAvatar.setOnAction(e -> pickAvatarImage());

        Button btnPickCover = new Button("🖼 Chọn ảnh bìa");
        btnPickCover.setStyle("-fx-background-color: #272d36; -fx-text-fill: white; -fx-font-size: 12px; "
                + "-fx-background-radius: 8px; -fx-cursor: hand; -fx-padding: 6 12;");
        btnPickCover.setOnAction(e -> pickCoverImage());

        imageButtons.getChildren().addAll(btnPickAvatar, btnPickCover);

        Label lblStatus = new Label();
        lblStatus.setStyle("-fx-text-fill: #ff6b6b; -fx-font-size: 12px;");
        lblStatus.setVisible(false);

        // Buttons Lưu và Hủy
        HBox actionButtons = new HBox(12);
        actionButtons.setAlignment(Pos.CENTER_RIGHT);
        actionButtons.setPadding(new Insets(10, 0, 0, 0));

        Button btnCancel = new Button("Hủy");
        btnCancel.setStyle("-fx-background-color: #2c323d; -fx-text-fill: #ffffff; "
                + "-fx-font-size: 13px; -fx-background-radius: 8px; -fx-cursor: hand; -fx-padding: 8 20;");
        btnCancel.setOnAction(e -> showViewMode());

        Button btnSave = new Button("Lưu thay đổi");
        btnSave.setStyle("-fx-background-color: #2196f3; -fx-text-fill: #ffffff; -fx-font-weight: bold; "
                + "-fx-font-size: 13px; -fx-background-radius: 8px; -fx-cursor: hand; -fx-padding: 8 24;");
        btnSave.setOnAction(e -> {
            String newDisplayName = txtDisplayName.getText().trim();
            if (newDisplayName.isEmpty()) {
                lblStatus.setText("Tên hiển thị không được để trống!");
                lblStatus.setVisible(true);
                return;
            }

            btnSave.setDisable(true);
            btnSave.setText("Đang lưu...");

            String newGender = cbGender.getValue();
            String newDob = txtDob.getText().trim();
            String newPhone = txtPhone.getText().trim();

            client.updateProfile(newDisplayName, currentUser.getBio(), selectedAvatarPath, selectedCoverPath,
                            newGender, newDob, newPhone)
                    .thenAccept(updated -> Platform.runLater(() -> {
                        this.currentUser = updated;
                        if (onProfileUpdated != null) {
                            onProfileUpdated.accept(updated);
                        }
                        showViewMode();
                    }))
                    .exceptionally(err -> {
                        Platform.runLater(() -> {
                            btnSave.setDisable(false);
                            btnSave.setText("Lưu thay đổi");
                            lblStatus.setText("Lỗi: " + err.getMessage());
                            lblStatus.setVisible(true);
                        });
                        return null;
                    });
        });

        actionButtons.getChildren().addAll(btnCancel, btnSave);

        editRoot.getChildren().addAll(lblHeader, fieldName, fieldGender, fieldDob, fieldPhone, imageButtons, lblStatus, actionButtons);
        contentContainer.getChildren().add(editRoot);
    }

    private void pickAvatarImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn ảnh đại diện");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Hình ảnh", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp")
        );
        File file = fileChooser.showOpenDialog(stage);
        if (file != null) {
            this.selectedAvatarPath = file.getAbsolutePath();
            currentUser.setAvatarUrl(selectedAvatarPath);
            client.updateProfile(currentUser.getDisplayName(), currentUser.getBio(), selectedAvatarPath,
                            selectedCoverPath, currentUser.getGender(), currentUser.getDateOfBirth(), currentUser.getPhoneNumber())
                    .thenAccept(updated -> Platform.runLater(() -> {
                        this.currentUser = updated;
                        if (onProfileUpdated != null) onProfileUpdated.accept(updated);
                        showViewMode();
                    }));
        }
    }

    private void pickCoverImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn ảnh bìa");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Hình ảnh", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp")
        );
        File file = fileChooser.showOpenDialog(stage);
        if (file != null) {
            this.selectedCoverPath = file.getAbsolutePath();
            currentUser.setCoverUrl(selectedCoverPath);
            client.updateProfile(currentUser.getDisplayName(), currentUser.getBio(), selectedAvatarPath,
                            selectedCoverPath, currentUser.getGender(), currentUser.getDateOfBirth(), currentUser.getPhoneNumber())
                    .thenAccept(updated -> Platform.runLater(() -> {
                        this.currentUser = updated;
                        if (onProfileUpdated != null) onProfileUpdated.accept(updated);
                        showViewMode();
                    }));
        }
    }

    private static Image loadCoverImage(String coverUrl) {
        if (coverUrl != null && !coverUrl.isBlank()) {
            File f = new File(coverUrl);
            if (f.exists()) {
                try {
                    return new Image(f.toURI().toString());
                } catch (Exception ignored) {}
            }
        }
        try {
            var stream = ProfileDialog.class.getResourceAsStream("/org/example/ungdungchat/client/images/default_cover.jpg");
            if (stream != null) {
                return new Image(stream);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static Image loadAvatarImage(String avatarUrl) {
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            File f = new File(avatarUrl);
            if (f.exists()) {
                try {
                    return new Image(f.toURI().toString());
                } catch (Exception ignored) {}
            }
        }
        try {
            var stream = ProfileDialog.class.getResourceAsStream("/org/example/ungdungchat/client/images/default_avatar.jpg");
            if (stream != null) {
                return new Image(stream);
            }
        } catch (Exception ignored) {}
        return null;
    }
}
