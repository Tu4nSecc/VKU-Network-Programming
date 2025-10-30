package com.vslchat.ui;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.DecimalFormat;
import java.util.Arrays;

public class MessageInputPanel extends JPanel {

    /* ===== Callback ra ngoài ===== */
    public interface Listener {
        default void onSendText(String text) {}
        default void onAttachFile(File f) {}
        default void onPickEmoji(String emoji) {}
        default void onStartRecord() {}
        default void onTogglePause(boolean paused) {}
        default void onCancelRecord() {}
        default void onFinishRecord() {}
    }
    private Listener listener;
    public void setListener(Listener l) { this.listener = l; }

    /* ===== UI chung ===== */
    private final CardLayout card = new CardLayout();
    private final JPanel cards = new JPanel(card);

    // soạn văn bản
    private final JButton btnLink   = iconButton("/com/vslchat/images/icon_home/link.png", 20, "Đính kèm...");
    private final JButton btnMic    = iconButton("/com/vslchat/images/icon_home/micro.png", 20, "Thu âm"); // tên file của bạn là micro.png
    private final JButton btnEmoji  = iconButton("/com/vslchat/images/icon_home/smiling-face.png", 20, "Emoji");
    private final JTextField input  = new JTextField();
    private final JButton btnSend   = iconButton("/com/vslchat/images/icon_home/send.png", 20, "Gửi");

    // thu âm
    private final JButton btnCancel = iconButton("/com/vslchat/images/icon_home/cancel.png", 18, "Huỷ");
    private final RecordingStrip strip = new RecordingStrip();
    private final JButton btnSendRec = iconButton("/com/vslchat/images/icon_home/send.png", 20, "Gửi ghi âm");


    private final JPopupMenu emojiPopup = new JPopupMenu();

    public MessageInputPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(8,12,8,12));
        setBackground(Color.WHITE);

        // ===== panel soạn =====
        JPanel typing = new JPanel(new GridBagLayout());
        typing.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0,6,0,6); c.gridy = 0;

        c.gridx=0; typing.add(btnLink, c);
        c.gridx=1; typing.add(btnMic, c);
        c.gridx=2; typing.add(btnEmoji, c);

        input.setBorder(new RoundedBorder(12));
        input.setPreferredSize(new Dimension(10,40));
        c.gridx=3; c.weightx=1; c.fill=GridBagConstraints.HORIZONTAL; typing.add(input, c);

        c.gridx=4; c.weightx=0; c.fill=GridBagConstraints.NONE; typing.add(btnSend, c);

        // ===== panel thu âm =====
        JPanel recording = new JPanel(new GridBagLayout());
        recording.setOpaque(false);
        GridBagConstraints r = new GridBagConstraints();
        r.insets = new Insets(0,6,0,6); r.gridy = 0;

        r.gridx=0; recording.add(btnCancel, r);
        r.gridx=1; r.weightx=1; r.fill=GridBagConstraints.HORIZONTAL; recording.add(strip, r);
        r.gridx=2; r.weightx=0; r.fill=GridBagConstraints.NONE; recording.add(btnSendRec, r);

        // cards
        cards.setOpaque(false);
        cards.add(typing, "typing");
        cards.add(recording, "record");
        add(cards, BorderLayout.CENTER);
        card.show(cards, "typing");

        buildEmojiPopup();

        // ===== events =====
        btnSend.addActionListener(e -> sendText());
        input.addActionListener(e -> sendText());

        btnEmoji.addActionListener(e -> {
            emojiPopup.pack();
            int h = emojiPopup.getPreferredSize().height;
            emojiPopup.show(btnEmoji, 0, -h); // popup nằm ngay phía trên icon
            btnEmoji.requestFocusInWindow();
        });

        btnLink.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                if (listener != null) listener.onAttachFile(fc.getSelectedFile());
            }
        });

        btnMic.addActionListener(e -> {
            if (listener != null) listener.onStartRecord();
            strip.start();
            card.show(cards, "record");
        });

        btnCancel.addActionListener(e -> {
            strip.stopAll(true);
            card.show(cards, "typing");
            if (listener != null) listener.onCancelRecord();
        });

        btnSendRec.addActionListener(e -> {
            strip.stopAll(false);
            card.show(cards, "typing");
            if (listener != null) listener.onFinishRecord();
        });
    }

    private void sendText() {
        String t = input.getText().trim();
        if (t.isEmpty()) return;
        if (listener != null) listener.onSendText(t);
        input.setText("");
    }

    private void buildEmojiPopup() {
        JPanel grid = new JPanel(new GridLayout(5,10,6,6));
        grid.setBorder(new EmptyBorder(10,10,10,10));
        grid.setBackground(Color.WHITE);
        for (String e : Arrays.asList(
                "😀","😁","😂","🤣","😊","😍","😘","😎","🤩","🤔",
                "🙄","😴","😭","😡","👍","👎","🙏","👏","🔥","💯",
                "🎉","🥳","😺","😻","🙈","🙉","🙊","🐶","🐱","🍀",
                "🍔","🍕","🍟","🍜","⚽","🏀","🏆","🎧","📷","📎",
                "🌈","💡","💤","👀","🤝","🧠","💻","📝","📌","⏳"
        )) {
            JButton b = new JButton(e);
            b.setFocusPainted(false);
            b.setBorder(new RoundedBorder(8));
            b.setBackground(Color.WHITE);
            b.addActionListener(ev -> {
                if (listener != null) listener.onPickEmoji(e);
                input.setText(input.getText()+e);
                emojiPopup.setVisible(false);
                input.requestFocusInWindow();
            });
            grid.add(b);
        }
        emojiPopup.setBorder(new RoundedBorder(12));
        emojiPopup.setPreferredSize(new Dimension(310,220));
        emojiPopup.setLayout(new BorderLayout());
        emojiPopup.add(grid, BorderLayout.CENTER);
    }

    /* ============ helpers ============ */
    private static JButton iconButton(String path, int size, String tip) {
        JButton b = new JButton(loadIcon(path, size));
        b.setToolTipText(tip);
        b.setBorder(new RoundedBorder(12));
        b.setBackground(new Color(245,245,247));
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(40,40));
        return b;
    }

    public static ImageIcon loadIcon(String path, int size) {
        try {
            Image img = new ImageIcon(MessageInputPanel.class.getResource(path))
                    .getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
            return new ImageIcon(img);
        } catch (Exception ex) { // fallback: chấm tròn
            BufferedImage bi = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = bi.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(70,70,75));
            g.fillOval(0,0,size,size);
            g.dispose();
            return new ImageIcon(bi);
        }
    }

    public static class RoundedBorder extends AbstractBorder {
        private final int r;
        public RoundedBorder(int r){ this.r=r; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(225,225,228));
            g2.drawRoundRect(x,y,w-1,h-1,r,r);
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c){ return new Insets(6,6,6,6); }
        @Override public Insets getBorderInsets(Component c, Insets in){ in.set(6,6,6,6); return in; }
    }

    /* ======= dải thu âm ======= */
    private class RecordingStrip extends JPanel {
        private final JButton pauseBtn =
                iconButton("/com/vslchat/images/icon_home/stop-button.png", 18, "Tạm dừng / Tiếp tục");
        private final Timer tick;
        private boolean paused = false;
        private int sec = 0;
        private final DecimalFormat fmt = new DecimalFormat("00");

        RecordingStrip() {
            setOpaque(true);
            setBackground(Color.WHITE);
            setBorder(new RoundedBorder(12));
            setPreferredSize(new Dimension(10,40));
            setLayout(new GridBagLayout());

            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(0,8,0,8); g.gridy = 0;
            g.gridx = 0; add(pauseBtn, g);

            pauseBtn.addActionListener(e -> {
                paused = !paused;
                if (listener != null) listener.onTogglePause(paused);
                repaint();
            });

            tick = new Timer(1000, (ActionEvent e) -> {
                if (!paused) { sec++; repaint(); }
            });
        }
        void start(){ sec=0; paused=false; tick.start(); repaint(); }
        void stopAll(boolean cancel){ tick.stop(); sec=0; paused=false; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w=getWidth(), h=getHeight();

            g2.setColor(new Color(245,245,247));
            g2.fillRoundRect(0,0,w,h,12,12);

            double p=Math.min(1.0,(sec%60)/60.0);
            int pw=(int)Math.round(p*(w-2));
            g2.setColor(new Color(56,149,255,90));
            g2.fillRoundRect(1,1,pw,h-2,12,12);

            String t = fmt.format(sec/60)+":"+fmt.format(sec%60);
            g2.setColor(new Color(60,60,65));
            g2.setFont(getFont().deriveFont(Font.BOLD,14f));
            FontMetrics fm=g2.getFontMetrics();
            int ty=(h-fm.getHeight())/2 + fm.getAscent();
            g2.drawString(t, 12, ty);
            g2.dispose();
        }
    }
}
