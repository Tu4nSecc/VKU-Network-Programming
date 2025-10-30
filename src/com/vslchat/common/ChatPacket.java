package com.vslchat.common;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.List;

public class ChatPacket implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    // ---- Loại gói tin ----
    public enum Type {
        AUTH_REQUEST, AUTH_OK, AUTH_FAIL,
        USER_LIST, SYSTEM,
        TEXT, IMAGE, FILE, AUDIO, STICKER,
        LEAVE
    }

    // ---- Trường dữ liệu ----
    private final Type type;
    private final String from;          // người gửi
    private final String to;            // người nhận: "ALL" hoặc username đích
    private final String text;          // payload text
    private final byte[] data;          // payload nhị phân
    private final String filename;      // tên file (nếu có)
    private final String mime;          // mime type (nếu có)
    private final Instant at;           // thời điểm tạo gói

    // USER_LIST
    private final List<String> users;

    // AUTH
    private final String username;
    private final String password;
    private final boolean register;

    // ---- Constructor nội bộ duy nhất ----
    private ChatPacket(
            Type type,
            String from,
            String to,
            String text,
            byte[] data,
            String filename,
            String mime,
            List<String> users,
            boolean register,
            String username,
            String password,
            Instant at
    ) {
        this.type = type;
        this.from = from;
        this.to = to;
        this.text = text;
        this.data = data;
        this.filename = filename;
        this.mime = mime;
        this.users = users;
        this.register = register;
        this.username = username;
        this.password = password;
        this.at = at;
    }

    // ---- Factory methods ----

    // AUTH
    public static ChatPacket authRequest(String username, String password, boolean register) {
        return new ChatPacket(
                Type.AUTH_REQUEST,
                null, "ALL",
                null,
                null, null, null,
                null,
                register, username, password,
                Instant.now()
        );
    }

    public static ChatPacket authOk(String info) {
        return new ChatPacket(
                Type.AUTH_OK,
                "SERVER", "ALL",
                info,
                null, null, null,
                null,
                false, null, null,
                Instant.now()
        );
    }

    public static ChatPacket authFail(String info) {
        return new ChatPacket(
                Type.AUTH_FAIL,
                "SERVER", "ALL",
                info,
                null, null, null,
                null,
                false, null, null,
                Instant.now()
        );
    }

    // SYSTEM & USER_LIST
    public static ChatPacket system(String text) {
        return new ChatPacket(
                Type.SYSTEM,
                null, "ALL",
                text,
                null, null, null,
                null,
                false, null, null,
                Instant.now()
        );
    }

    public static ChatPacket userList(List<String> users) {
        return new ChatPacket(
                Type.USER_LIST,
                null, "ALL",
                null,
                null, null, null,
                users,
                false, null, null,
                Instant.now()
        );
    }

    // TEXT
    // Broadcast
    public static ChatPacket text(String from, String text) {
        return new ChatPacket(
                Type.TEXT,
                from, "ALL",
                text,
                null, null, "text/plain",
                null,
                false, null, null,
                Instant.now()
        );
    }

    // 1-1
    public static ChatPacket text(String from, String to, String text) {
        String dest = (to == null || to.isBlank()) ? "ALL" : to;
        return new ChatPacket(
                Type.TEXT,
                from, dest,
                text,
                null, null, "text/plain",
                null,
                false, null, null,
                Instant.now()
        );
    }

    // IMAGE / FILE / AUDIO / STICKER  (mặc định broadcast; nếu cần 1-1 bạn có thể thêm overload có 'to')
    public static ChatPacket image(String from, String filename, byte[] pngBytes) {
        return new ChatPacket(
                Type.IMAGE,
                from, "ALL",
                null,
                pngBytes, filename, "image/png",
                null,
                false, null, null,
                Instant.now()
        );
    }

    public static ChatPacket file(String from, String filename, String mime, byte[] bytes) {
        return new ChatPacket(
                Type.FILE,
                from, "ALL",
                null,
                bytes, filename, mime,
                null,
                false, null, null,
                Instant.now()
        );
    }

    public static ChatPacket audio(String from, String filename, byte[] wavBytes) {
        return new ChatPacket(
                Type.AUDIO,
                from, "ALL",
                null,
                wavBytes, filename, "audio/wav",
                null,
                false, null, null,
                Instant.now()
        );
    }

    public static ChatPacket sticker(String from, String filename, byte[] pngBytes) {
        return new ChatPacket(
                Type.STICKER,
                from, "ALL",
                null,
                pngBytes, filename, "image/png",
                null,
                false, null, null,
                Instant.now()
        );
    }

    public static ChatPacket leave(String from) {
        return new ChatPacket(
                Type.LEAVE,
                from, "ALL",
                null,
                null, null, null,
                null,
                false, null, null,
                Instant.now()
        );
    }

    // ---- Getters ----
    public Type getType() { return type; }
    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getText() { return text; }
    public byte[] getData() { return data; }
    public String getFilename() { return filename; }
    public String getMime() { return mime; }
    public Instant getAt() { return at; }
    public List<String> getUsers() { return users; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public boolean isRegister() { return register; }
}
