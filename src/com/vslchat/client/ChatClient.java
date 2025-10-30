package com.vslchat.client;

import com.vslchat.common.ChatPacket;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.text.Normalizer;
import java.util.Locale;

public class ChatClient {

    public interface Listener {
        void onPacket(ChatPacket pkt);
        default void onDisconnect(Exception e) {}
    }

    private final String host;
    private final int port;

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;

    private Listener listener;

    // Tên người dùng gõ (display) và tên chuẩn hoá (logic)
    private String usernameDisplay;
    private String usernameNormalized;

    // Đệm gói USER_LIST gần nhất để phát lại khi UI gắn listener
    private volatile ChatPacket lastUserList;

    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void setListener(Listener l) {
        this.listener = l;
        // phát lại USER_LIST gần nhất (nếu có) để UI mới không bị hụt
        if (l != null && lastUserList != null) {
            try { l.onPacket(lastUserList); } catch (Exception ignore) {}
        }
    }

    public String username() { return usernameDisplay; }
    public String usernameNormalized() { return usernameNormalized; }

    public void connect(String usernameInput, String password, boolean register) throws Exception {
        this.usernameDisplay = usernameInput;
        this.usernameNormalized = normalize(usernameInput);

        socket = new Socket(host, port);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in  = new ObjectInputStream(socket.getInputStream());

        // gửi AUTH
        out.writeObject(ChatPacket.authRequest(usernameInput, password, register));
        out.flush();

        // thread nhận
        Thread t = new Thread(() -> {
            try {
                while (true) {
                    ChatPacket pkt = (ChatPacket) in.readObject();

                    if (pkt.getType() == ChatPacket.Type.USER_LIST) {
                        lastUserList = pkt; // buffer
                    }

                    Listener l = this.listener;
                    if (l != null) l.onPacket(pkt);
                }
            } catch (Exception e) {
                Listener l = this.listener;
                if (l != null) l.onDisconnect(e);
            }
        }, "client-reader");
        t.setDaemon(true);
        t.start();
    }

    public void disconnect() {
        try { socket.close(); } catch (Exception ignore) {}
    }

    public void sendText(String text, String to) throws Exception {
        out.writeObject(ChatPacket.text(this.usernameDisplay, to, text));
        out.flush();
    }

    // --- utils ---
    private static String normalize(String s) {
        if (s == null) return null;
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+","");
        return t.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]","");
    }
}
