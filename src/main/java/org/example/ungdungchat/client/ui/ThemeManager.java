package org.example.ungdungchat.client.ui;

import javafx.scene.Scene;
import java.util.prefs.Preferences;

/**
 * Quản lý chế độ giao diện Sáng / Tối (Light & Dark Theme) toàn cục.
 *
 * <p>Lưu cấu hình bằng {@link Preferences}, tự động cập nhật styleClass trên Scene root
 * cho mọi màn hình chính lẫn AppDialog popup.</p>
 *
 * @author Senior JavaFX Developer
 */
public final class ThemeManager {
    private static final String PREF_DARK_MODE = "messenger_dark_mode";
    private static final Preferences PREFS = Preferences.userNodeForPackage(ThemeManager.class);

    private static boolean darkMode = PREFS.getBoolean(PREF_DARK_MODE, false);

    private ThemeManager() {}

    /** Kiểm tra xem chế độ tối có đang kích hoạt không */
    public static boolean isDarkMode() {
        return darkMode;
    }

    /** Thiết lập chế độ giao diện sáng hoặc tối và lưu cấu hình */
    public static void setDarkMode(boolean isDark, Scene scene) {
        darkMode = isDark;
        PREFS.putBoolean(PREF_DARK_MODE, isDark);
        if (scene != null) {
            applyTheme(scene);
        }
    }

    /** Đổi trạng thái giao diện qua lại giữa sáng và tối */
    public static boolean toggleTheme(Scene scene) {
        setDarkMode(!darkMode, scene);
        return darkMode;
    }

    /**
     * Áp dụng stylesheet chuẩn và styleClass theme vào Scene.
     *
     * @param scene Scene cần áp dụng
     */
    public static void applyTheme(Scene scene) {
        if (scene == null || scene.getRoot() == null) return;

        // Đảm bảo nạp base.css nếu chưa có
        String cssBase = ThemeManager.class.getResource("/org/example/ungdungchat/client/css/base.css") != null
                ? ThemeManager.class.getResource("/org/example/ungdungchat/client/css/base.css").toExternalForm()
                : ThemeManager.class.getResource("/org/example/ungdungchat/style.css") != null
                ? ThemeManager.class.getResource("/org/example/ungdungchat/style.css").toExternalForm() : null;

        if (cssBase != null && !scene.getStylesheets().contains(cssBase)) {
            scene.getStylesheets().add(cssBase);
        }

        if (darkMode) {
            if (!scene.getRoot().getStyleClass().contains("dark-mode")) {
                scene.getRoot().getStyleClass().add("dark-mode");
            }
        } else {
            scene.getRoot().getStyleClass().remove("dark-mode");
        }
    }
}
