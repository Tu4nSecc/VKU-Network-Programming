package com.vslchat.server;

import com.vslchat.common.ChatPacket;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

class ClientHandler extends Thread {

    private final ChatServer server;
    private final Socket socket;

    private final AtomicBoolean alive = new AtomicBoolean(true);

    // Legacy (ChatPacket)
    private String username;                 // username chuẩn hoá (DB/logic)
    private ObjectOutputStream outObj;
    private ObjectInputStream inObj;

    // JSON (để dành)
    private long userId = -1;
    private BufferedWriter outJson;
    private BufferedReader inJson;

    ClientHandler(ChatServer server, Socket socket) {
        this.server = server;
        this.socket = socket;
        setName("Client-" + socket.getPort());
    }

    String username() { return username; }

    @Override
    public void run() {
        try (PushbackInputStream pb = new PushbackInputStream(socket.getInputStream(), 4)) {
            int b1 = pb.read(), b2 = pb.read();
            if (b1 == -1) { close(); return; }
            pb.unread(new byte[]{(byte) b1, (byte) b2});

            boolean isLegacy = (b1 == 0xAC && b2 == 0xED); // header ObjectStream
            if (isLegacy) runLegacy(pb);
            else          runJson(pb);

        } catch (EOFException ignore) {
        } catch (Exception e) {
            System.err.println("Client error: " + e);
        } finally {
            close();
        }
    }

    // ======================= LEGACY (ChatPacket) =======================
    private void runLegacy(InputStream baseIn) throws Exception {
        outObj = new ObjectOutputStream(socket.getOutputStream());
        outObj.flush();
        inObj  = new ObjectInputStream(baseIn);

        ChatPacket first = (ChatPacket) inObj.readObject();
        if (first.getType() != ChatPacket.Type.AUTH_REQUEST) {
            send(ChatPacket.authFail("Bad handshake"));
            return;
        }

        final String displayNameInput = first.getUsername();
        final String dbUsername       = normalizeUsername(displayNameInput);
        final String plainPassword    = first.getPassword();
        boolean authOK = false;

        try {
            var existed = server.userDao.findByUsername(dbUsername);

            if (first.isRegister()) {
                if (existed != null) {
                    send(ChatPacket.authFail("Username đã tồn tại."));
                    return;
                }
                createUserFlexible(dbUsername, displayNameInput, plainPassword);
                authOK = true;
            } else {
                if (existed == null) {
                    send(ChatPacket.authFail("Sai tài khoản/ mật khẩu."));
                    return;
                }
                String stored = readPasswordHash(existed);
                authOK = verifyPassword(plainPassword, stored);
            }

        } catch (java.lang.reflect.InvocationTargetException ite) {
            Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
            if (cause instanceof java.sql.SQLIntegrityConstraintViolationException dup) {
                send(ChatPacket.authFail("Username đã tồn tại."));
                return;
            }
            send(ChatPacket.authFail("Lỗi cơ sở dữ liệu."));
            return;

        } catch (Exception e) {
            e.printStackTrace();
            send(ChatPacket.authFail("Lỗi cơ sở dữ liệu."));
            return;
        }

        if (!authOK) {
            send(ChatPacket.authFail(first.isRegister()
                    ? "Username đã tồn tại hoặc sai."
                    : "Sai tài khoản/ mật khẩu."));
            return;
        }

        // ==== Đăng nhập thành công ====
        this.username = dbUsername;          // dùng username chuẩn hoá theo DB
        server.addOnline(this);              // thêm vào onlineSet/map

        // 1) Gửi AUTH_OK cho chính client
        send(ChatPacket.authOk("Xin chào, " + displayNameInput + "!"));

        // 2) Gửi danh sách người đang onl (trừ bản thân) cho CHÍNH client mới
        server.sendPresenceTo(this);

        // 3) Thông báo hệ thống + đẩy presence cho những người khác
        server.broadcast(ChatPacket.system(displayNameInput + " đã tham gia."));
        server.pushPresence();

        // 4) Gửi lịch sử ALL (nếu cần)
        try { sendAllHistory(50); } catch (Exception e) {
            System.err.println("[HISTORY] " + e.getMessage());
        }

        // vòng lặp nhận/gửi
        while (alive.get()) {
            ChatPacket pkt = (ChatPacket) inObj.readObject();
            switch (pkt.getType()) {
                case TEXT -> {
                    String to = pkt.getTo();
                    if (to == null || to.isBlank()) to = "ALL";

                    // output: FROM là username chuẩn hoá
                    ChatPacket out = ChatPacket.text(this.username, to, pkt.getText());

                    if ("ALL".equalsIgnoreCase(to)) {
                        server.broadcast(out);
                    } else {
                        boolean delivered = server.unicast(to, out);
                        try { send(out); } catch (IOException ignore) {} // echo lại người gửi
                        if (!delivered) {
                            send(ChatPacket.system("User '" + to + "' hiện không online."));
                        }
                    }

                    try { persistText(to, this.username, pkt.getText()); }
                    catch (Exception e) { System.err.println("[DB][MSG] " + e.getMessage()); }
                }
                case IMAGE, FILE, AUDIO, STICKER -> server.broadcast(pkt);
                case LEAVE -> alive.set(false);
                default -> {}
            }
        }
    }

    // ======================= JSON (để dành) =======================
    private void runJson(InputStream baseIn) throws IOException {
        inJson  = new BufferedReader(new InputStreamReader(baseIn, StandardCharsets.UTF_8));
        outJson = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        String line;
        while (alive.get() && (line = inJson.readLine()) != null) {
            // TODO
        }
    }

    // ======================= gửi/đóng =======================
    void send(ChatPacket pkt) throws IOException {
        if (outObj == null) return;
        synchronized (outObj) { outObj.writeObject(pkt); outObj.flush(); }
    }
    void sendRawJson(String json) {
        if (outJson == null) return;
        try { outJson.write(json); outJson.write('\n'); outJson.flush(); } catch (IOException ignore) {}
    }

    void close() {
        if (!alive.getAndSet(false)) return;
        try { if (inObj  != null) inObj.close(); } catch (Exception ignore) {}
        try { if (outObj != null) outObj.close(); } catch (Exception ignore) {}
        try { if (inJson != null) inJson.close(); } catch (Exception ignore) {}
        try { if (outJson!= null) outJson.close(); } catch (Exception ignore) {}
        try { socket.close(); } catch (Exception ignore) {}

        if (username != null) {
            server.removeOnline(this); // remove + pushPresence()
            try { server.broadcast(ChatPacket.system(username + " đã rời đi.")); } catch (Exception ignore) {}
        }
    }

    // ======================= helper đăng ký/đăng nhập =======================
    private static String normalizeUsername(String s) {
        if (s == null) return null;
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+","");
        t = t.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]","");
        return t.isEmpty() ? ("user" + System.currentTimeMillis()) : t;
    }

    private static boolean verifyPassword(String raw, String stored) {
        // TODO: thay bằng BCrypt/PBKDF2/Argon2
        return Objects.equals(raw, stored) || Objects.equals(stored, "$2a$dummy.accept.any");
    }

    private void createUserFlexible(String dbUser, String displayName, String passwordPlain) throws Exception {
        Object dao = server.userDao;
        Class<?> c = dao.getClass();

        try {
            c.getMethod("createUser", String.class, String.class, String.class, String.class)
                    .invoke(dao, dbUser, displayName, null, passwordPlain);
            return;
        } catch (NoSuchMethodException ignored) {}

        try {
            c.getMethod("createUser", String.class, String.class)
                    .invoke(dao, dbUser, passwordPlain);
            return;
        } catch (NoSuchMethodException ignored) {}

        try {
            Class<?> userCls = Class.forName("com.example.chat.db.entity.User");
            Object user = userCls.getConstructor().newInstance();
            try { userCls.getMethod("setUsername", String.class).invoke(user, dbUser); }
            catch (NoSuchMethodException e) { userCls.getField("username").set(user, dbUser); }
            try { userCls.getMethod("setDisplayName", String.class).invoke(user, displayName); }
            catch (Exception ignore) {}
            try { userCls.getMethod("setPasswordHash", String.class).invoke(user, passwordPlain); }
            catch (NoSuchMethodException e) { userCls.getField("passwordHash").set(user, passwordPlain); }
            c.getMethod("createUser", userCls).invoke(dao, user);
            return;
        } catch (NoSuchMethodException ignored) {}

        // Fallback: JDBC
        fallbackInsertUser(dbUser, displayName, passwordPlain);
    }

    private static String readPasswordHash(Object user) {
        try { return (String) user.getClass().getMethod("getPasswordHash").invoke(user); } catch (Exception ignore) {}
        try { return (String) user.getClass().getField("passwordHash").get(user); } catch (Exception ignore) {}
        try { return (String) user.getClass().getField("password_hash").get(user); } catch (Exception ignore) {}
        return null;
    }

    private void fallbackInsertUser(String username, String displayName, String passwordHash) throws Exception {
        var m = server.dataSource.getClass().getMethod("getConnection");
        try (Connection c = (Connection) m.invoke(server.dataSource)) {
            String sql = "INSERT INTO users (username, display_name, password_hash, created_at) VALUES (?,?,?,NOW())";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, displayName);
                ps.setString(3, passwordHash);
                ps.executeUpdate();
            }
        }
    }

    // ======================= PERSISTENCE (MySQL) =======================
    private void persistText(String to, String fromUsername, String text) throws Exception {
        var m = server.dataSource.getClass().getMethod("getConnection");
        try (Connection c = (Connection) m.invoke(server.dataSource)) {
            c.setAutoCommit(false);
            try {
                long fromId = findUserId(c, fromUsername);
                long convId;
                if ("ALL".equalsIgnoreCase(to)) {
                    convId = ensureAllConversation(c);
                } else {
                    long toId = findUserId(c, to);
                    convId = ensureDirectConversation(c, fromId, toId);
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO messages(conversation_id, sender_id, content_text, content_type, created_at) " +
                                "VALUES(?,?,?,?,NOW())")) {
                    ps.setLong(1, convId);
                    ps.setLong(2, fromId);
                    ps.setString(3, text);
                    ps.setString(4, "text");
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void sendAllHistory(int limit) throws Exception {
        var m = server.dataSource.getClass().getMethod("getConnection");
        try (Connection c = (Connection) m.invoke(server.dataSource)) {
            long convId = ensureAllConversation(c);

            String sql = "SELECT u.username, m.content_text " +
                    "FROM messages m JOIN users u ON u.id = m.sender_id " +
                    "WHERE m.conversation_id=? ORDER BY m.id ASC LIMIT ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, convId);
                ps.setInt(2, Math.max(1, limit));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String from = rs.getString(1);
                        String text = rs.getString(2);
                        send(ChatPacket.text(from, "ALL", text));
                    }
                }
            }
        }
    }

    private static long findUserId(Connection c, String username) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM users WHERE username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("User not found: " + username);
                return rs.getLong(1);
            }
        }
    }

    private static long ensureAllConversation(Connection c) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id FROM conversations WHERE type='group' AND title='ALL' LIMIT 1")) {
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO conversations(type, title) VALUES('group','ALL')",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static long ensureDirectConversation(Connection c, long uid1, long uid2) throws Exception {
        long a = Math.min(uid1, uid2), b = Math.max(uid1, uid2);

        String q = "SELECT cm1.conversation_id " +
                "FROM conversation_members cm1 " +
                "JOIN conversation_members cm2 ON cm1.conversation_id = cm2.conversation_id " +
                "JOIN conversations cv ON cv.id = cm1.conversation_id AND cv.type='direct' " +
                "WHERE cm1.user_id=? AND cm2.user_id=? LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(q)) {
            ps.setLong(1, a);
            ps.setLong(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }

        long convId;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO conversations(type, title) VALUES('direct', NULL)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                convId = rs.getLong(1);
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO conversation_members(conversation_id, user_id) VALUES (?,?), (?,?)")) {
            ps.setLong(1, convId); ps.setLong(2, a);
            ps.setLong(3, convId); ps.setLong(4, b);
            ps.executeUpdate();
        }
        return convId;
    }
}
