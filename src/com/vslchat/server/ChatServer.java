package com.vslchat.server;

import com.vslchat.common.ChatPacket;

// ==== đổi import này cho đúng project của bạn ====
import com.vslchat.db.DataSourceProvider;
import com.vslchat.db.dao.ConversationDao;
import com.vslchat.db.dao.MessageDao;
import com.vslchat.db.dao.ReceiptDao;
import com.vslchat.db.dao.UserDao;

import javax.sql.DataSource;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public class ChatServer {

    private final int listenPort;
    private ServerSocket serverSocket;

    // Online tracking
    private final Map<String, ClientHandler> onlineByName = new ConcurrentHashMap<>();
    private final Set<ClientHandler> allHandlers          = ConcurrentHashMap.newKeySet();
    // Tập duy nhất lưu mọi username (chuẩn hoá) đang online
    private final Set<String> onlineSet                   = ConcurrentHashMap.newKeySet();

    // DB
    final DataSourceProvider dataSource;
    public final UserDao userDao;
    public final ConversationDao conversationDao;
    public final MessageDao messageDao;
    public final ReceiptDao receiptDao;

    // JSON rooms (để dành)
    public final Map<Long, CopyOnWriteArraySet<ClientHandler>> rooms = new ConcurrentHashMap<>();

    public ChatServer(int port) throws Exception {
        this.listenPort = port;

        final String jdbcUrl =
                "jdbc:mysql://127.0.0.1:3306/chatapp"
                        + "?user=root"
                        + "&password="
                        + "&useSSL=false&serverTimezone=UTC&characterEncoding=utf8";
        dataSource = new DataSourceProvider(jdbcUrl, 8);
        dataSource.init();

        userDao         = newDao(UserDao.class);
        conversationDao = newDao(ConversationDao.class);
        messageDao      = newDao(MessageDao.class);
        receiptDao      = newDao(ReceiptDao.class);
    }

    private <T> T newDao(Class<T> clazz) {
        try {
            Constructor<T> c1 = clazz.getConstructor(dataSource.getClass());
            return c1.newInstance(dataSource);
        } catch (NoSuchMethodException ignore) {
        } catch (Exception e) {
            throw new RuntimeException("Create " + clazz.getSimpleName() + " with DataSourceProvider failed", e);
        }

        try {
            Class<?> dspIface = Class.forName("com.vslchat.db.DataSourceProvider");
            Constructor<T> c2 = clazz.getConstructor(dspIface);
            return c2.newInstance(dataSource);
        } catch (ClassNotFoundException | NoSuchMethodException ignore) {
        } catch (Exception e) {
            throw new RuntimeException("Create " + clazz.getSimpleName() + " with DSP iface failed", e);
        }

        DataSource ds = extractDataSource();
        if (ds != null) {
            try {
                Constructor<T> c3 = clazz.getConstructor(DataSource.class);
                return c3.newInstance(ds);
            } catch (NoSuchMethodException ignore) {
            } catch (Exception e) {
                throw new RuntimeException("Create " + clazz.getSimpleName() + " with DataSource failed", e);
            }
        }
        throw new RuntimeException("No suitable constructor for " + clazz.getName());
    }

    private DataSource extractDataSource() {
        try {
            for (String m : new String[]{"getDataSource", "dataSource", "get"}) {
                try {
                    Object v = dataSource.getClass().getMethod(m).invoke(dataSource);
                    if (v instanceof DataSource ds) return ds;
                } catch (NoSuchMethodException ignore) {}
            }
            try {
                return (DataSource) dataSource.getClass()
                        .getMethod("unwrap", Class.class)
                        .invoke(dataSource, DataSource.class);
            } catch (NoSuchMethodException ignore) {}
        } catch (Exception ignore) {}
        return null;
    }

    // ===== Online API =====
    void addOnline(ClientHandler h) {
        allHandlers.add(h);
        onlineByName.put(h.username(), h);
        onlineSet.add(h.username());
    }

    void removeOnline(ClientHandler h) {
        allHandlers.remove(h);
        onlineByName.remove(h.username());
        onlineSet.remove(h.username());
        pushPresence(); // phát lại cho mọi người khi có người rời
    }

    void broadcast(ChatPacket pkt) {
        for (ClientHandler h : allHandlers) {
            try { h.send(pkt); } catch (IOException ignore) {}
        }
    }

    boolean unicast(String toUsername, ChatPacket pkt) {
        ClientHandler h = onlineByName.get(toUsername);
        if (h == null) return false;
        try { h.send(pkt); return true; } catch (IOException e) { return false; }
    }

    /** Gửi danh sách online (KHÔNG gồm chính h) chỉ cho client h. */
    public void sendPresenceTo(ClientHandler h) {
        List<String> snapshot = new ArrayList<>(onlineSet);
        Collections.sort(snapshot);
        try {
            List<String> list = new ArrayList<>();
            for (String name : snapshot) {
                if (!name.equals(h.username())) {
                    list.add(name + "|1");
                }
            }
            h.send(ChatPacket.userList(list));
            System.out.println("[presence][to=" + h.username() + "] " + list);
        } catch (IOException ignore) {}
    }

    /** Phát danh sách online tới TẤT CẢ clients, mỗi người không thấy chính mình. */
    public void pushPresence() {
        List<String> snapshot = new ArrayList<>(onlineSet);
        Collections.sort(snapshot);
        for (ClientHandler h : allHandlers) {
            try {
                List<String> list = new ArrayList<>();
                for (String name : snapshot) {
                    if (!name.equals(h.username())) {
                        list.add(name + "|1");
                    }
                }
                h.send(ChatPacket.userList(list));
            } catch (IOException ignore) {}
        }
    }

    // ====== JSON rooms (để dành) ======
    void joinRoom(long conversationId, ClientHandler handler) {
        rooms.computeIfAbsent(conversationId, k -> new CopyOnWriteArraySet<>()).add(handler);
    }
    void leaveRoom(long conversationId, ClientHandler handler) {
        var set = rooms.get(conversationId);
        if (set != null) { set.remove(handler); if (set.isEmpty()) rooms.remove(conversationId); }
    }
    void broadcastToRoom(long conversationId, String jsonPacket) {
        var set = rooms.get(conversationId);
        if (set == null) return;
        for (ClientHandler ch : set) ch.sendRawJson(jsonPacket);
    }

    // lifecycle
    public void start() throws IOException {
        serverSocket = new ServerSocket(listenPort);
        System.out.println("[BOOT] Server listening on port " + listenPort);
        while (true) {
            Socket s = serverSocket.accept();
            System.out.println("[BOOT] Accepted " + s.getRemoteSocketAddress());
            new ClientHandler(this, s).start();
        }
    }

    public static void main(String[] args) throws Exception {
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 5555;
        new ChatServer(port).start();
    }
}
