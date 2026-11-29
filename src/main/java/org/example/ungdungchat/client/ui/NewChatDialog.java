package org.example.ungdungchat.client.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.example.ungdungchat.client.net.ChatClient;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.User;

import java.util.*;
import java.util.function.Consumer;

/**
 * Hộp thoại "Cuộc trò chuyện mới" chuẩn Messenger Desktop với 2 tab:
 * Tab 1: "Nhắn tin" (Tìm kiếm người dùng và mở chat 1-1 tức thì)
 * Tab 2: "Tạo nhóm" (Đặt tên nhóm, chọn bạn bè qua checkbox, chip danh sách và kiểm tra điều kiện >= 2 người).
 *
 * <p>Hiển thị lỗi tiếng Việt trực tiếp bên trong dialog mà không đóng màn hình khi gặp sự cố.</p>
 *
 * @author Senior JavaFX Developer
 */
public class NewChatDialog {

    private NewChatDialog() {}

    /**
     * Mở hộp thoại tạo cuộc trò chuyện mới.
     *
     * @param client ChatClient hiện tại
     * @param onConversationCreated Callback nhận cuộc hội thoại vừa tạo
     */
    public static void show(ChatClient client, Consumer<Conversation> onConversationCreated) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle("Cuộc trò chuyện mới");

        VBox root = new VBox(10);
        root.setPadding(new Insets(16));
        root.getStyleClass().add("app-dialog-root");
        if (ThemeManager.isDarkMode()) {
            root.getStyleClass().add("dark-mode");
        }

        Label lblHeader = new Label("Bắt đầu cuộc trò chuyện");
        lblHeader.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: -color-text;");

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-background-color: transparent;");

        // =========================================================================
        // TAB 1: NHẮN TIN 1-1
        // =========================================================================
        Tab tabDirect = new Tab("Nhắn tin");
        VBox boxDirect = new VBox(10);
        boxDirect.setPadding(new Insets(12, 4, 12, 4));

        TextField txtSearchUser = new TextField();
        txtSearchUser.setPromptText("Tìm theo username hoặc tên hiển thị...");
        txtSearchUser.getStyleClass().add("txt-search");

        Label lblDirectError = new Label();
        lblDirectError.setStyle("-fx-text-fill: -color-danger; -fx-font-size: 12px;");
        lblDirectError.setVisible(false);
        lblDirectError.setManaged(false);

        ListView<User> listUsers = new ListView<>();
        listUsers.setPrefHeight(250);
        listUsers.setStyle("-fx-background-color: transparent; -fx-border-color: -color-divider; -fx-border-radius: 8;");
        listUsers.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    HBox box = new HBox(10);
                    box.setAlignment(Pos.CENTER_LEFT);
                    box.setPadding(new Insets(4, 6, 4, 6));

                    Avatar av = new Avatar(item.getDisplayName(), item.getAvatarUrl(), 16, "ONLINE".equals(item.getStatus()));

                    VBox names = new VBox(2);
                    Label nameLbl = new Label(item.getDisplayName());
                    nameLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-text; -fx-font-size: 13px;");
                    Label userLbl = new Label("@" + item.getUsername());
                    userLbl.setStyle("-fx-text-fill: -color-text-secondary; -fx-font-size: 11px;");
                    names.getChildren().addAll(nameLbl, userLbl);

                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);

                    Button btnChat = new Button("Nhắn tin");
                    btnChat.getStyleClass().add("btn-primary");
                    btnChat.setStyle("-fx-font-size: 11px; -fx-padding: 4 10;");
                    btnChat.setOnAction(e -> {
                        lblDirectError.setVisible(false);
                        lblDirectError.setManaged(false);
                        List<String> memberIds = List.of(client.getCurrentUser().getId(), item.getId());
                        client.createConversation(Conversation.TYPE_DIRECT, item.getDisplayName(), memberIds)
                                .thenAccept(conv -> Platform.runLater(() -> {
                                    dialog.close();
                                    if (onConversationCreated != null) {
                                        onConversationCreated.accept(conv);
                                    }
                                }))
                                .exceptionally(ex -> {
                                    Platform.runLater(() -> {
                                        lblDirectError.setText("Lỗi: " + ex.getMessage());
                                        lblDirectError.setVisible(true);
                                        lblDirectError.setManaged(true);
                                    });
                                    return null;
                                });
                    });

                    box.getChildren().addAll(av, names, spacer, btnChat);
                    setGraphic(box);
                }
            }
        });

        // Tìm kiếm khi gõ
        txtSearchUser.textProperty().addListener((obs, oldV, newV) -> {
            if (newV == null || newV.trim().isBlank()) {
                listUsers.getItems().clear();
                return;
            }
            client.searchUsers(newV.trim()).thenAccept(res -> Platform.runLater(() -> {
                // Loại trừ chính mình
                res.removeIf(u -> client.getCurrentUser() != null && u.getId().equals(client.getCurrentUser().getId()));
                listUsers.getItems().setAll(res);
            }));
        });

        boxDirect.getChildren().addAll(txtSearchUser, lblDirectError, listUsers);
        tabDirect.setContent(boxDirect);

        // =========================================================================
        // TAB 2: TẠO NHÓM
        // =========================================================================
        Tab tabGroup = new Tab("Tạo nhóm");
        VBox boxGroup = new VBox(10);
        boxGroup.setPadding(new Insets(12, 4, 12, 4));

        TextField txtGroupName = new TextField();
        txtGroupName.setPromptText("Đặt tên nhóm trò chuyện...");
        txtGroupName.getStyleClass().add("txt-search");

        Label lblGroupError = new Label();
        lblGroupError.setStyle("-fx-text-fill: -color-danger; -fx-font-size: 12px;");
        lblGroupError.setVisible(false);
        lblGroupError.setManaged(false);

        // Khu vực hiển thị chip các thành viên đã chọn
        FlowPane chipsPane = new FlowPane(6, 6);
        chipsPane.setPrefWrapLength(380);
        chipsPane.setPadding(new Insets(4));
        chipsPane.setStyle("-fx-background-color: -color-surface; -fx-background-radius: 8; -fx-min-height: 36;");

        final Set<User> selectedUsers = new LinkedHashSet<>();

        ListView<User> listFriends = new ListView<>();
        listFriends.setPrefHeight(180);
        listFriends.setStyle("-fx-background-color: transparent; -fx-border-color: -color-divider; -fx-border-radius: 8;");

        Button btnCreateGroup = new Button("Tạo nhóm");
        btnCreateGroup.getStyleClass().add("btn-primary");
        btnCreateGroup.setDisable(true);

        final Runnable[] updateChipsAndState = new Runnable[1];
        updateChipsAndState[0] = () -> {
            chipsPane.getChildren().clear();
            for (User u : selectedUsers) {
                HBox chip = new HBox(4);
                chip.setAlignment(Pos.CENTER_LEFT);
                chip.setStyle("-fx-background-color: -color-hover; -fx-background-radius: 14; -fx-padding: 3 8;");
                Label chipName = new Label(u.getDisplayName());
                chipName.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: -color-text;");
                Button btnRemove = new Button("×");
                btnRemove.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 0 2; -fx-font-weight: bold;");
                btnRemove.setOnAction(e -> {
                    selectedUsers.remove(u);
                    listFriends.refresh();
                    updateChipsAndState[0].run();
                });
                chip.getChildren().addAll(chipName, btnRemove);
                chipsPane.getChildren().add(chip);
            }

            boolean nameValid = !txtGroupName.getText().trim().isBlank();
            // Cần tối thiểu 1 người khác (cộng với mình là >= 2)
            boolean countValid = selectedUsers.size() >= 1;
            btnCreateGroup.setDisable(!nameValid || !countValid);
        };

        txtGroupName.textProperty().addListener((obs, o, n) -> updateChipsAndState[0].run());

        listFriends.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    HBox box = new HBox(10);
                    box.setAlignment(Pos.CENTER_LEFT);
                    box.setPadding(new Insets(3, 6, 3, 6));

                    CheckBox cb = new CheckBox();
                    cb.setSelected(selectedUsers.contains(item));
                    cb.setOnAction(e -> {
                        if (cb.isSelected()) {
                            selectedUsers.add(item);
                        } else {
                            selectedUsers.remove(item);
                        }
                        updateChipsAndState[0].run();
                    });

                    Avatar av = new Avatar(item.getDisplayName(), item.getAvatarUrl(), 14, false);
                    Label nameLbl = new Label(item.getDisplayName() + " (@" + item.getUsername() + ")");
                    nameLbl.setStyle("-fx-text-fill: -color-text; -fx-font-size: 12px;");

                    box.getChildren().addAll(cb, av, nameLbl);
                    setGraphic(box);
                }
            }
        });

        // Tải danh sách bạn bè / người dùng
        client.getFriends().thenAccept(friends -> Platform.runLater(() -> {
            if (friends != null && !friends.isEmpty()) {
                listFriends.getItems().setAll(friends);
            } else {
                client.searchUsers("").thenAccept(allUsers -> Platform.runLater(() -> {
                    allUsers.removeIf(u -> client.getCurrentUser() != null && u.getId().equals(client.getCurrentUser().getId()));
                    listFriends.getItems().setAll(allUsers);
                }));
            }
        }));

        btnCreateGroup.setOnAction(e -> {
            lblGroupError.setVisible(false);
            lblGroupError.setManaged(false);

            String groupName = txtGroupName.getText().trim();
            List<String> memberIds = new ArrayList<>();
            memberIds.add(client.getCurrentUser().getId());
            for (User u : selectedUsers) {
                memberIds.add(u.getId());
            }

            client.createConversation(Conversation.TYPE_GROUP, groupName, memberIds)
                    .thenAccept(conv -> Platform.runLater(() -> {
                        dialog.close();
                        if (onConversationCreated != null) {
                            onConversationCreated.accept(conv);
                        }
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            lblGroupError.setText(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                            lblGroupError.setVisible(true);
                            lblGroupError.setManaged(true);
                        });
                        return null;
                    });
        });

        boxGroup.getChildren().addAll(txtGroupName, lblGroupError, new Label("Thành viên đã chọn:"), chipsPane, listFriends, btnCreateGroup);
        tabGroup.setContent(boxGroup);

        tabPane.getTabs().addAll(tabDirect, tabGroup);
        root.getChildren().addAll(lblHeader, tabPane);

        Scene scene = new Scene(root, 440, 480);
        ThemeManager.applyTheme(scene);
        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }
}
