package com.vslchat.ui;

import com.vslchat.client.ChatClient;
import com.vslchat.common.ChatPacket;
import com.vslchat.common.IOUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.text.Normalizer;
import java.util.List;
import java.util.*;

public class ChatClientApp extends JFrame implements ChatClient.Listener {

    // ===== Model / state =====
    private final ChatClient client;
    private String myName;
    private String myUsernameNorm;

    private String selectedUser = "ALL";

    static class UserItem {
        final String name;     // dùng để gửi (username chuẩn hoá)
        final boolean online;
        final String label;    // nhãn hiển thị
        UserItem(String name, boolean online) { this(name, online, name); }
        UserItem(String name, boolean online, String label) {
            this.name = name; this.online = online; this.label = label != null ? label : name;
        }
        @Override public String toString() { return label; }
    }

    private final DefaultListModel<UserItem> usersModel = new DefaultListModel<>();

    private final Map<String, List<Component>> threadUi = new LinkedHashMap<>();
    private String currentThread = "ALL";

    private JPanel messages;
    private JList<UserItem> userList;
    private JPanel chatArea;
    private JPanel rightPanel;
    private MessageInputPanel inputBar;

    private final Color BRAND_BLUE = new Color(0, 122, 255);
    private final Color INACTIVE_FG = new Color(90, 90, 90);
    private List<TabItem> tabItems = new ArrayList<>();
    private JPanel tabContent;
    private JLabel avatarLabel;
    private JLabel nameLabel;

    public ChatClientApp(ChatClient client) {
        super("VSL Chat");
        this.client = client;
        this.client.setListener(this);
        this.myName = client.username();
        this.myUsernameNorm = client.usernameNormalized();

        buildUi();

        threadUi.put("ALL", new ArrayList<>());
        currentThread = "ALL";

        setSize(950, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private static String normalize(String s) {
        if (s == null) return null;
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+","");
        return t.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]","");
    }

    private JPanel createNavButtonPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(46, 51, 58));
        panel.setBorder(new EmptyBorder(10, 6, 10, 6));
        panel.setPreferredSize(new Dimension(56, 0));

        panel.add(createNavButton("/com/vslchat/images/icon_home/message.png", "Chat"));
        panel.add(Box.createVerticalStrut(14));
        panel.add(createNavButton("/com/vslchat/images/icon_home/mail.png", "Mail"));
        panel.add(Box.createVerticalStrut(14));
        panel.add(createNavButton("/com/vslchat/images/icon_home/user.png", "Users"));
        panel.add(Box.createVerticalGlue());
        panel.add(createNavButton("/com/vslchat/images/icon_home/log_out.png", "Logout"));
        return panel;
    }

    private void buildUi() {
        JPanel navPanel = createNavButtonPanel();

        userList = new JList<>(usersModel);
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(true);
            row.setBackground(isSelected ? new Color(230,240,255) : Color.WHITE);

            int size = 10;
            JComponent dot = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    g.setColor(value.online ? new Color(0,180,0) : new Color(160,160,160));
                    g.fillOval(0, 0, size, size);
                }
                @Override public Dimension getPreferredSize() { return new Dimension(size, size); }
            };

            JLabel label = new JLabel(value.label);
            label.setBorder(new EmptyBorder(4,8,4,8));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));
            left.setOpaque(false);
            left.add(dot);
            left.add(label);

            row.add(left, BorderLayout.WEST);
            return row;
        });

        userList.addListSelectionListener(e -> {
            UserItem v = userList.getSelectedValue();
            if (v != null) {
                selectedUser = v.name;
                switchThread(selectedUser);
            }
        });

        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createLineBorder(new Color(220,220,220)));

        JPanel leftContainer = new JPanel(new BorderLayout());
        leftContainer.add(navPanel, BorderLayout.WEST);
        leftContainer.add(userScroll, BorderLayout.CENTER);
        leftContainer.setPreferredSize(new Dimension(250, 0));

        messages = new JPanel();
        messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
        messages.setBackground(Color.WHITE);
        JScrollPane scroll = new JScrollPane(messages);
        scroll.setBorder(null);

        inputBar = new MessageInputPanel();
        inputBar.setEnabled(false);
        inputBar.setListener(new MessageInputPanel.Listener() {
            @Override public void onSendText(String text) {
                try {
                    client.sendText(text, selectedUser);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChatClientApp.this,
                            "Không gửi được:\n" + ex.getMessage(),
                            "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
            @Override public void onAttachFile(File f) { }
            @Override public void onStartRecord()   { }
            @Override public void onTogglePause(boolean paused) { }
            @Override public void onCancelRecord()  { }
            @Override public void onFinishRecord()  { }
        });

        chatArea = new JPanel(new BorderLayout());
        chatArea.setBackground(Color.WHITE);
        chatArea.add(scroll, BorderLayout.CENTER);
        chatArea.add(inputBar, BorderLayout.SOUTH);

        rightPanel = createRightPanel();

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftContainer, chatArea);
        mainSplit.setDividerLocation(250);
        JSplitPane finalSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mainSplit, rightPanel);
        finalSplit.setDividerLocation(650);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(8,8,8,8));
        root.setBackground(new Color(236,237,240));
        root.add(finalSplit, BorderLayout.CENTER);
        setContentPane(root);

        usersModel.clear();
        usersModel.addElement(new UserItem("ALL", true, "ALL"));
        userList.setSelectedIndex(0);
    }

    private JPanel createRightPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(245,245,247));
        panel.setBorder(new EmptyBorder(12,12,12,12));

        ImageIcon ico = loadAvatarIcon(myName, 64);
        avatarLabel = new JLabel(ico);
        avatarLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        nameLabel = new JLabel(myName != null ? myName : "");
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 18f));
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(avatarLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(nameLabel);
        panel.add(Box.createVerticalStrut(16));

        JPanel tabsBar = createTabsBar();
        panel.add(tabsBar);

        tabContent = new JPanel();
        tabContent.setOpaque(false);
        tabContent.setLayout(new BorderLayout());
        tabContent.setPreferredSize(new Dimension(0, 220));
        panel.add(tabContent);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private ImageIcon loadAvatarIcon(String username, int size) {
        try {
            File f = new File("data/avatars/" + username + ".png");
            if (f.exists()) {
                Image img = new ImageIcon(f.getAbsolutePath()).getImage()
                        .getScaledInstance(size, size, Image.SCALE_SMOOTH);
                return new ImageIcon(img);
            }
        } catch (Exception ignored) {}
        return MessageInputPanel.loadIcon("/icons/dog.png", size);
    }

    private JPanel createTabsBar() {
        JPanel bar = new JPanel();
        bar.setLayout(new BoxLayout(bar, BoxLayout.X_AXIS));
        bar.setBackground(new Color(245,245,247));
        bar.setBorder(new EmptyBorder(0,0,8,0));

        String[] labels = {"Media", "Files", "Links", "Music"};
        for (int i = 0; i < labels.length; i++) {
            TabItem ti = makeTab(labels[i]);
            tabItems.add(ti);
            bar.add(ti.wrap);
            if (i < labels.length - 1) bar.add(Box.createHorizontalStrut(18));
        }

        if (!tabItems.isEmpty()) selectTab(tabItems.get(0));
        return bar;
    }

    private TabItem makeTab(String text) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setForeground(INACTIVE_FG);
        btn.setFont(btn.getFont().deriveFont(14f));

        JPanel underline = new JPanel();
        underline.setPreferredSize(new Dimension(0, 3));
        underline.setOpaque(true);
        underline.setBackground(new Color(245,245,247));

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(btn, BorderLayout.CENTER);
        wrap.add(underline, BorderLayout.SOUTH);

        TabItem item = new TabItem(wrap, btn, underline);
        btn.addActionListener(e -> selectTab(item));
        return item;
    }

    private void selectTab(TabItem selected) {
        for (TabItem it : tabItems) {
            boolean active = (it == selected);
            it.button.setForeground(active ? BRAND_BLUE : INACTIVE_FG);
            it.button.setFont(it.button.getFont().deriveFont(active ? Font.BOLD : Font.PLAIN));
            it.underline.setBackground(active ? BRAND_BLUE : new Color(245,245,247));
        }
    }

    private static class TabItem {
        final JPanel wrap;
        final JButton button;
        final JPanel underline;
        TabItem(JPanel wrap, JButton button, JPanel underline) {
            this.wrap = wrap; this.button = button; this.underline = underline;
        }
    }

    private List<Component> ensureThread(String key) {
        return threadUi.computeIfAbsent(key, k -> new ArrayList<>());
    }

    private void switchThread(String key) {
        if (key == null) key = "ALL";
        currentThread = key;

        List<Component> items = ensureThread(key);
        messages.removeAll();
        for (Component c : items) {
            messages.add(c);
            messages.add(Box.createVerticalStrut(6));
        }
        messages.revalidate();
        messages.repaint();

        JScrollBar v = ((JScrollPane) messages.getParent().getParent()).getVerticalScrollBar();
        SwingUtilities.invokeLater(() -> v.setValue(v.getMaximum()));
    }

    private void appendToThread(String key, Component bubble) {
        List<Component> list = ensureThread(key);
        list.add(bubble);

        if (key.equals(currentThread)) {
            messages.add(bubble);
            messages.add(Box.createVerticalStrut(6));
            messages.revalidate();
            JScrollBar v = ((JScrollPane) messages.getParent().getParent()).getVerticalScrollBar();
            SwingUtilities.invokeLater(() -> v.setValue(v.getMaximum()));
        }
    }

    private void addTextMessage(String from, String text, boolean isMine, String to) {
        String key;
        if (to == null || to.isBlank() || to.equalsIgnoreCase("ALL")) {
            key = "ALL";
        } else {
            key = isMine ? to : from;
        }
        Component bubble = ChatBubble.text(from, text, isMine);
        appendToThread(key, bubble);
    }

    private void addSystem(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.GRAY);
        l.setBorder(new EmptyBorder(6, 12, 6, 12));
        appendToThread("ALL", new ChatBubble(l, false));
    }

    private void addImage(String from, byte[] png, boolean mine) {
        ImageIcon icon = new ImageIcon(png);
        int maxW = 200;
        if (icon.getIconWidth() > maxW) {
            int w = maxW;
            int h = (int) (icon.getIconHeight() * (w / (double) icon.getIconWidth()));
            icon = new ImageIcon(icon.getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH));
        }
        appendToThread(currentThread, ChatBubble.image(from, icon, mine));
    }

    private void saveBytes(String filename, byte[] data) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(filename));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (FileOutputStream fos = new FileOutputStream(fc.getSelectedFile())) {
                fos.write(data);
                addSystem("Lưu file: " + fc.getSelectedFile().getName());
            } catch (Exception ex) {
                addSystem("Lỗi lưu: " + ex.getMessage());
            }
        }
    }

    @Override public void onPacket(ChatPacket pkt) {
        SwingUtilities.invokeLater(() -> {
            switch (pkt.getType()) {
                case AUTH_OK -> {
                    addSystem(pkt.getText());
                    myName = client.username();
                    myUsernameNorm = client.usernameNormalized();
                    if (nameLabel != null) nameLabel.setText(myName);
                    if (avatarLabel != null) avatarLabel.setIcon(loadAvatarIcon(myName, 64));
                    inputBar.setEnabled(true);
                }
                case AUTH_FAIL -> {
                    addSystem("AUTH FAIL: " + pkt.getText());
                    inputBar.setEnabled(false);
                }
                case SYSTEM -> addSystem(pkt.getText());

                // QUAN TRỌNG: dùng updateUsers (không merge)
                case USER_LIST -> updateUsers(pkt.getUsers());

                case TEXT -> {
                    boolean isMine = myUsernameNorm != null &&
                            normalize(pkt.getFrom()).equals(myUsernameNorm);
                    addTextMessage(pkt.getFrom(), pkt.getText(), isMine, pkt.getTo());
                }

                case IMAGE, STICKER -> {
                    boolean mine = myName != null && myName.equals(pkt.getFrom());
                    addImage(pkt.getFrom(), pkt.getData(), mine);
                }
                case FILE -> {
                    boolean mine = myName != null && myName.equals(pkt.getFrom());
                    appendToThread(currentThread, ChatBubble.file(pkt.getFrom(), pkt.getFilename(),
                            e -> saveBytes(pkt.getFilename(), pkt.getData()), mine));
                }
                case AUDIO -> {
                    IOUtil.playWav(pkt.getData());
                    boolean mine = myName != null && myName.equals(pkt.getFrom());
                    appendToThread(currentThread, ChatBubble.file(pkt.getFrom(), "(Voice) " + pkt.getFilename(),
                            e -> saveBytes(pkt.getFilename(), pkt.getData()), mine));
                }
                case LEAVE -> addSystem(pkt.getFrom() + " rời chat.");
            }
        });
    }

    private void updateUsers(List<String> users) {
        if (myUsernameNorm == null || myUsernameNorm.isBlank()) {
            myUsernameNorm = client.usernameNormalized();
        }
        String prev = selectedUser;

        usersModel.clear();
        usersModel.addElement(new UserItem("ALL", true)); // luôn có ALL

        LinkedHashSet<String> seen = new LinkedHashSet<>();

        if (users != null) {
            for (String raw : users) {
                if (raw == null) continue;
                String name = raw.trim();
                int bar = raw.indexOf('|');
                if (bar > 0) name = raw.substring(0, bar).trim();
                if (name.isEmpty() || "ALL".equalsIgnoreCase(name)) continue;

                String norm = normalize(name);
                if (norm == null || norm.isBlank()) continue;

                if (myUsernameNorm != null && norm.equals(myUsernameNorm)) continue; // ẩn chính mình
                if (!seen.add(norm)) continue; // lọc trùng

                usersModel.addElement(new UserItem(norm, true, name));
                ensureThread(norm);
            }
        }

        int idx = 0;
        if (prev != null) {
            for (int i = 0; i < usersModel.size(); i++) {
                if (usersModel.get(i).name.equals(prev)) { idx = i; break; }
            }
        }
        userList.setSelectedIndex(idx);
    }

    @Override public void onDisconnect(Exception e) {
        SwingUtilities.invokeLater(() ->
                addSystem("Ngắt kết nối" + (e != null ? (": " + e.getMessage()) : "")));
    }

    private JButton createNavButton(String resPath, String tooltip) {
        JButton btn = new JButton(MessageInputPanel.loadIcon(resPath, 24));
        btn.setToolTipText(tooltip);
        btn.setPreferredSize(new Dimension(44, 44));
        btn.setMaximumSize(new Dimension(44, 44));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.addActionListener(e -> {
            if ("Logout".equals(tooltip)) {
                int ok = JOptionPane.showConfirmDialog(this, "Đăng xuất?", "Logout", JOptionPane.YES_NO_OPTION);
                if (ok == JOptionPane.YES_OPTION) { client.disconnect(); dispose(); }
            } else {
                JOptionPane.showMessageDialog(this, tooltip + " clicked");
            }
        });
        return btn;
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new LoginDialog(null, true).setVisible(true));
    }
}
