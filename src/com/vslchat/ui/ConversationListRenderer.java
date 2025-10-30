package com.vslchat.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ConversationListRenderer extends JPanel implements ListCellRenderer<String> {

    private final JLabel avatarLabel = new JLabel();
    private final JLabel nameLabel = new JLabel();
    private final JLabel lastMessageLabel = new JLabel();

    public ConversationListRenderer() {
        setLayout(new BorderLayout(10, 0)); // Padding cho avatar và nội dung
        setBorder(new EmptyBorder(5, 10, 5, 10)); // Padding tổng thể

        // Cấu hình Avatar
        avatarLabel.setFont(new Font("Segoe UI Emoji", Font.BOLD, 36));
        avatarLabel.setHorizontalAlignment(SwingConstants.CENTER);
        avatarLabel.setPreferredSize(new Dimension(50, 50));

        // Cấu hình Tên và Tin nhắn cuối
        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        lastMessageLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lastMessageLabel.setForeground(Color.GRAY);

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.add(nameLabel);
        textPanel.add(lastMessageLabel);
        textPanel.setOpaque(false);

        add(avatarLabel, BorderLayout.WEST);
        add(textPanel, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends String> list,
                                                  String value,
                                                  int index,
                                                  boolean isSelected,
                                                  boolean cellHasFocus) {

        // Phân tích dữ liệu giả lập (Tên người dùng - Tin nhắn)
        String[] parts = value.split(" - ", 2);
        String name = parts[0];
        String lastMessage = parts.length > 1 ? parts[1] : "Chưa có tin nhắn.";

        // Thiết lập dữ liệu
        nameLabel.setText(name);
        lastMessageLabel.setText(lastMessage);

        // Giả lập Avatar dựa trên tên
        String avatar = switch (name.split(" ")[0]) {
            case "Dogecoin" -> "🐶";
            case "VSL" -> "⚙️";
            case "Guest_123" -> "👤";
            default -> "💬";
        };
        avatarLabel.setText(avatar);

        // Thiết lập màu nền khi chọn
        if (isSelected) {
            setBackground(list.getSelectionBackground());
            nameLabel.setForeground(Color.BLACK);
            lastMessageLabel.setForeground(Color.DARK_GRAY);
        } else {
            setBackground(list.getBackground());
            nameLabel.setForeground(Color.BLACK);
            lastMessageLabel.setForeground(Color.GRAY);
        }

        return this;
    }
}