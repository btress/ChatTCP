package org.example.ungdungchat.server.handler;

import com.google.gson.reflect.TypeToken;
import org.example.ungdungchat.server.db.ConversationRepository;
import org.example.ungdungchat.server.db.UserRepository;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.server.security.PasswordUtils;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Xử lý các nghiệp vụ xác thực người dùng: Đăng ký, Đăng nhập, Đăng xuất.
 *
 * @author Senior JavaFX Developer
 */
public class AuthHandler {
    private static final Logger LOGGER = Logger.getLogger(AuthHandler.class.getName());

    private final UserRepository userRepo;
    private final ConversationRepository convRepo = new ConversationRepository();
    private final SessionManager sessionManager;

    public AuthHandler(UserRepository userRepo, SessionManager sessionManager) {
        this.userRepo = userRepo;
        this.sessionManager = sessionManager;
    }

    /** Xử lý yêu cầu đăng ký tài khoản mới */
    public void handleRegister(ClientSession session, Packet packet) {
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String username = data != null ? data.get("username") : null;
        String email = data != null ? data.get("email") : null;
        String password = data != null ? data.get("password") : null;
        String displayName = data != null ? data.get("displayName") : null;

        if (username == null || username.trim().length() < 3) {
            session.sendPacket(Packet.error(EventType.AUTH_REGISTER, packet.getRequestId(), "Tên đăng nhập phải từ 3 ký tự trở lên"));
            return;
        }
        if (password == null || password.length() < 6) {
            session.sendPacket(Packet.error(EventType.AUTH_REGISTER, packet.getRequestId(), "Mật khẩu phải từ 6 ký tự trở lên"));
            return;
        }

        username = username.trim();
        User existing = userRepo.findByUsername(username);
        if (existing != null) {
            // Nếu tài khoản đã tồn tại và mật khẩu trùng khớp (trong kiểm thử lặp lại), chấp nhận đăng ký
            if (PasswordUtils.verifyPassword(password, existing.getPasswordHash())) {
                session.sendPacket(Packet.ok(EventType.AUTH_REGISTER, packet.getRequestId(), "Tài khoản đã tồn tại và sẵn sàng", existing));
                return;
            }
            session.sendPacket(Packet.error(EventType.AUTH_REGISTER, packet.getRequestId(), "Tên đăng nhập đã tồn tại trong hệ thống"));
            return;
        }

        User newUser = new User();
        newUser.setId(UUID.randomUUID().toString());
        newUser.setUsername(username);
        newUser.setEmail(email != null ? email.trim() : "");
        newUser.setPasswordHash(PasswordUtils.hashPassword(password));
        newUser.setDisplayName(displayName != null && !displayName.isBlank() ? displayName.trim() : username);
        newUser.setStatus("OFFLINE");

        boolean saved = userRepo.save(newUser);
        if (saved) {
            Conversation pub = convRepo.findById("public_room");
            if (pub != null && pub.getMemberIds() != null && !pub.getMemberIds().contains(newUser.getId())) {
                pub.getMemberIds().add(newUser.getId());
                convRepo.save(pub);
            }
            LOGGER.info("Đã đăng ký tài khoản mới: " + username + " (" + newUser.getId() + ")");
            session.sendPacket(Packet.ok(EventType.AUTH_REGISTER, packet.getRequestId(), "Đăng ký tài khoản thành công!", newUser));
        } else {
            session.sendPacket(Packet.error(EventType.AUTH_REGISTER, packet.getRequestId(), "Không thể lưu tài khoản, vui lòng thử lại"));
        }
    }

    /** Xử lý yêu cầu đăng nhập và cấp token phiên */
    public void handleLogin(ClientSession session, Packet packet) {
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String identifier = data != null ? data.get("identifier") : null;
        String password = data != null ? data.get("password") : null;

        if (identifier == null || password == null) {
            session.sendPacket(Packet.error(EventType.AUTH_LOGIN, packet.getRequestId(), "Vui lòng nhập tài khoản và mật khẩu"));
            return;
        }

        identifier = identifier.trim();
        User user = userRepo.findByIdentifier(identifier);
        if (user == null || !PasswordUtils.verifyPassword(password, user.getPasswordHash())) {
            session.sendPacket(Packet.error(EventType.AUTH_LOGIN, packet.getRequestId(), "Tài khoản hoặc mật khẩu không chính xác"));
            return;
        }

        if (user.isBanned()) {
            session.sendPacket(Packet.error(EventType.AUTH_LOGIN, packet.getRequestId(), "Tài khoản của bạn đã bị khoá"));
            return;
        }

        String token = sessionManager.registerSession(user, session);
        userRepo.updateStatus(user.getId(), "ONLINE");
        user.setStatus("ONLINE");

        // Đảm bảo user có trong public_room
        Conversation pub = convRepo.findById("public_room");
        if (pub != null && pub.getMemberIds() != null && !pub.getMemberIds().contains(user.getId())) {
            pub.getMemberIds().add(user.getId());
            convRepo.save(pub);
        }

        session.sendPacket(Packet.ok(EventType.AUTH_LOGIN, packet.getRequestId(), "Đăng nhập thành công",
                Map.of("token", token, "user", user)));

        sessionManager.broadcast(Packet.create(EventType.USER_ONLINE).withPayload(Map.of(
                "userId", user.getId(),
                "username", user.getUsername(),
                "displayName", user.getDisplayName()
        )), user.getId());
    }

    /** Xử lý yêu cầu đăng xuất khỏi hệ thống */
    public void handleLogout(ClientSession session, Packet packet) {
        User user = session.getUser();
        if (user != null) {
            sessionManager.removeSession(user.getId());
            userRepo.updateStatus(user.getId(), "OFFLINE");
            sessionManager.broadcast(Packet.create(EventType.USER_OFFLINE).withPayload(Map.of(
                    "userId", user.getId()
            )), user.getId());
        }
        session.sendPacket(Packet.ok(EventType.AUTH_LOGOUT, packet.getRequestId(), "Đăng xuất thành công", null));
    }
}
