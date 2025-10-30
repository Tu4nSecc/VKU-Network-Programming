package com.vslchat.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;

/**
 * Đại diện cho một bong bóng chat, chứa nội dung (text, image, file).
 * Căn lề trái (người khác) hoặc phải (tin nhắn của mình).
 */
public class ChatBubble extends JPanel {

    // Màu sắc mặc định
    private static final Color BUBBLE_COLOR_MINE = new Color(175, 219, 255); // Xanh nhạt
    private static final Color BUBBLE_COLOR_THEIRS = new Color(240, 240, 240); // Xám/Trắng nhạt

    /**
     * Constructor chính tạo một bong bóng chat.
     * @param contentPanel JPanel chứa nội dung (JLabel, JTextArea, JComponent khác).
     * @param isMine true nếu là tin nhắn của mình (căn phải), false nếu là của người khác (căn trái).
     */
    public ChatBubble(JComponent contentPanel, boolean isMine) {
        // JPanel chính (để căn lề)
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        setOpaque(false);
        setBorder(new EmptyBorder(0, 5, 0, 5)); // Padding cho bong bóng

        // Bọc nội dung trong RoundedPanel
        Color color = isMine ? BUBBLE_COLOR_MINE : BUBBLE_COLOR_THEIRS;
        int radius = 15;

        RoundedPanel bubble = new RoundedPanel(radius, color);
        bubble.setLayout(new BorderLayout());
        bubble.setBorder(new EmptyBorder(8, 12, 8, 12)); // Padding bên trong bong bóng

        // Đặt nội dung vào bong bóng
        contentPanel.setOpaque(false); // Đảm bảo nội dung không che nền bo tròn
        bubble.add(contentPanel, BorderLayout.CENTER);

        // Giới hạn chiều rộng tối đa (ví dụ 70% frame/parent)
        int maxWidth = 500;
        bubble.setMaximumSize(new Dimension(maxWidth, bubble.getPreferredSize().height));

        // Thêm bong bóng vào ChatBubble (căn lề)
        if (isMine) {
            add(Box.createHorizontalGlue()); // Đẩy sang phải
            add(bubble);
        } else {
            add(bubble);
            add(Box.createHorizontalGlue()); // Đẩy sang trái
        }
    }

    // --- Factory Methods cho các loại nội dung ---

    /**
     * Tạo bong bóng cho tin nhắn TEXT.
     */
    public static ChatBubble text(String from, String text, boolean isMine) {
        JPanel textPanel = new JPanel(new BorderLayout());

        JLabel fromLabel = new JLabel(from);
        fromLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        fromLabel.setForeground(isMine ? new Color(0, 0, 0, 180) : new Color(0, 0, 0, 180));

        JTextArea textArea = new JTextArea(text);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setEditable(false);
        textArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        textArea.setOpaque(false);

        textPanel.add(fromLabel, BorderLayout.NORTH);
        textPanel.add(textArea, BorderLayout.CENTER);
        textPanel.setBorder(new EmptyBorder(0, 0, 0, 0));

        return new ChatBubble(textPanel, isMine);
    }

    /**
     * Tạo bong bóng cho tin nhắn IMAGE.
     */
    public static ChatBubble image(String from, ImageIcon icon, boolean isMine) {
        JPanel imagePanel = new JPanel(new BorderLayout());

        JLabel fromLabel = new JLabel(from + " (Gửi ảnh)");
        fromLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        fromLabel.setForeground(isMine ? Color.BLUE.darker() : Color.GRAY.darker());

        JLabel imageLabel = new JLabel(icon);
        imageLabel.setBorder(BorderFactory.createLineBorder(new Color(0, 0, 0, 50)));

        imagePanel.add(fromLabel, BorderLayout.NORTH);
        imagePanel.add(imageLabel, BorderLayout.CENTER);

        return new ChatBubble(imagePanel, isMine);
    }

    /**
     * Tạo bong bóng cho tin nhắn FILE/AUDIO (có nút tải/phát).
     */
    public static ChatBubble file(String from, String filename, ActionListener action, boolean isMine) {
        JPanel filePanel = new JPanel(new BorderLayout(5, 0));

        JLabel fromLabel = new JLabel(from);
        fromLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        fromLabel.setForeground(isMine ? Color.BLUE.darker() : Color.GRAY.darker());

        JLabel fileIconLabel = new JLabel("📎 "); // Icon kẹp giấy
        fileIconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));

        JLabel filenameLabel = new JLabel(filename);
        filenameLabel.setFont(new Font("SansSerif", Font.ITALIC, 13));

        JButton actionButton = new JButton("Tải về");
        if (filename.toLowerCase().contains("wav") || filename.toLowerCase().contains("voice")) {
            actionButton.setText("Phát/Tải");
        }
        actionButton.addActionListener(action);
        actionButton.setMargin(new Insets(2, 5, 2, 5));
        actionButton.setFocusPainted(false);

        JPanel content = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        content.setOpaque(false);
        content.add(fileIconLabel);
        content.add(filenameLabel);

        filePanel.add(fromLabel, BorderLayout.NORTH);
        filePanel.add(content, BorderLayout.CENTER);
        filePanel.add(actionButton, BorderLayout.EAST);

        return new ChatBubble(filePanel, isMine);
    }
}