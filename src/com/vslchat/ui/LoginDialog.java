package com.vslchat.ui;

import com.vslchat.client.ChatClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
public class LoginDialog extends JDialog {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private File selectedAvatar;

    public LoginDialog(Frame parent, boolean modal) {
        super(parent, "Login / Sign Up", modal);

        // Panel trái chứa ảnh minh họa
        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        setScaledImage(imageLabel, "src/com/vslchat/images/login/login.jpg", 420, 400);
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.add(imageLabel, BorderLayout.CENTER);

        // Panel phải chứa login/signup
        JPanel loginPanel = createLoginPanel();
        JPanel signUpPanel = createSignUpPanel();
        cardPanel.add(loginPanel, "login");
        cardPanel.add(signUpPanel, "signup");

        // Split layout 60% - 40%
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, cardPanel);
        splitPane.setResizeWeight(0.6);
        splitPane.setEnabled(false);

        setContentPane(splitPane);
        setSize(750, 420);
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));
        panel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Member Login", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        // Username
        gbc.gridy++; gbc.gridwidth = 2;
        JTextField userField = new RoundJTextField(15, "Username");
        panel.add(userField, gbc);

        // Password
        gbc.gridy++;
        JPasswordField passField = new RoundJPasswordField(15, "Password");
        panel.add(passField, gbc);

        // Login button
        gbc.gridy++;
        JButton loginBtn = new JButton("LOGIN");
        styleButton(loginBtn, new Color(0, 153, 0));
        panel.add(loginBtn, gbc);

        // Forgot + sign up
        gbc.gridy++;
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        bottomPanel.setOpaque(false);
        JButton forgotBtn = new JButton("Forgot Password?");
        JButton signUpBtn = new JButton("Sign Up");
        makeLinkStyle(forgotBtn);
        makeLinkStyle(signUpBtn);
        bottomPanel.add(forgotBtn);
        bottomPanel.add(signUpBtn);
        panel.add(bottomPanel, gbc);

        // Action
        loginBtn.addActionListener(e -> {
            try {
                ChatClient client = new ChatClient("localhost", 5555);
                String username = userField.getText().trim();
                client.connect(username, new String(passField.getPassword()), false);
                JOptionPane.showMessageDialog(this, "Login thành công!");
                dispose();
                SwingUtilities.invokeLater(() -> new ChatClientApp(client).setVisible(true)); // <— TRUYỀN CLIENT
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Login thất bại: " + ex.getMessage());
            }
        });

        signUpBtn.addActionListener(e -> cardLayout.show(cardPanel, "signup"));

        return panel;
    }

    private JPanel createSignUpPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));
        panel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Create Account", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        // Username
        gbc.gridy++;
        JTextField userField = new RoundJTextField(15, "Username");
        panel.add(userField, gbc);

        // Password
        gbc.gridy++;
        JPasswordField passField = new RoundJPasswordField(15, "Password");
        panel.add(passField, gbc);

        // Confirm password
        gbc.gridy++;
        JPasswordField confirmField = new RoundJPasswordField(15, "Confirm Password");
        panel.add(confirmField, gbc);

        // Avatar chọn file
        gbc.gridy++;
        JPanel avatarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        avatarPanel.setOpaque(false);
        JButton avatarBtn = new JButton("Choose Avatar");
        styleButton(avatarBtn, new Color(100, 149, 237));
        JLabel avatarPreview = new JLabel();
        avatarPanel.add(avatarBtn);
        avatarPanel.add(avatarPreview);
        panel.add(avatarPanel, gbc);

        avatarBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                selectedAvatar = chooser.getSelectedFile();
                ImageIcon icon = new ImageIcon(
                        new ImageIcon(selectedAvatar.getAbsolutePath())
                                .getImage().getScaledInstance(40, 40, Image.SCALE_SMOOTH)
                );
                avatarPreview.setIcon(icon);
            }
        });

        // Buttons
        gbc.gridy++;
        JButton signUpBtn = new JButton("SIGN UP");
        styleButton(signUpBtn, new Color(0, 153, 153));
        JButton backBtn = new JButton("Back to Login");
        styleButton(backBtn, Color.GRAY);

        JPanel btnPanel = new JPanel(new FlowLayout());
        btnPanel.setOpaque(false);
        btnPanel.add(signUpBtn);
        btnPanel.add(backBtn);
        panel.add(btnPanel, gbc);

        // Actions
        signUpBtn.addActionListener(e -> {
            if (userField.getText().isEmpty() ||
                    passField.getPassword().length == 0 ||
                    confirmField.getPassword().length == 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ!");
                return;
            }
            if (!new String(passField.getPassword()).equals(new String(confirmField.getPassword()))) {
                JOptionPane.showMessageDialog(this, "Mật khẩu không khớp!");
                return;
            }
            try {
                String username = userField.getText().trim();
                ChatClient client = new ChatClient("localhost", 5555);
                client.connect(username, new String(passField.getPassword()), true);

                // Lưu avatar (nếu có chọn)
                if (selectedAvatar != null) {
                    Path dir = Path.of("data", "avatars");
                    Files.createDirectories(dir);
                    BufferedImage img = ImageIO.read(selectedAvatar);
                    Path out = dir.resolve(username + ".png");
                    ImageIO.write(img, "png", out.toFile());
                }

                JOptionPane.showMessageDialog(this, "Đăng ký thành công!");
                cardLayout.show(cardPanel, "login");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Đăng ký thất bại: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(cardPanel, "login"));

        return panel;
    }

    private void styleButton(JButton btn, Color bg) {
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setPreferredSize(new Dimension(180, 40));
        btn.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);

        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 25, 25);
                g2.dispose();
                super.paint(g, c);
            }
        });
    }

    private void makeLinkStyle(JButton btn) {
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setForeground(Color.BLUE.darker());
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void setScaledImage(JLabel label, String path, int w, int h) {
        ImageIcon rawIcon = new ImageIcon(path);
        Image scaled = rawIcon.getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH);
        label.setIcon(new ImageIcon(scaled));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginDialog(null, true).setVisible(true));
    }
}

// --- Custom round text fields with placeholder ---
class RoundJTextField extends JTextField {
    private final String placeholder;
    public RoundJTextField(int size, String placeholder) {
        super(size);
        this.placeholder = placeholder;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
    }
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
        g2.dispose();
        super.paintComponent(g);

        if (getText().isEmpty() && !isFocusOwner()) {
            g.setColor(Color.GRAY);
            g.setFont(getFont().deriveFont(Font.ITALIC));
            g.drawString(placeholder, 15, getHeight()/2 + 5);
        }
    }
}

class RoundJPasswordField extends JPasswordField {
    private final String placeholder;
    public RoundJPasswordField(int size, String placeholder) {
        super(size);
        this.placeholder = placeholder;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
    }
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
        g2.dispose();
        super.paintComponent(g);

        if (getPassword().length == 0 && !isFocusOwner()) {
            g.setColor(Color.GRAY);
            g.setFont(getFont().deriveFont(Font.ITALIC));
            g.drawString(placeholder, 15, getHeight()/2 + 5);
        }
    }
}
