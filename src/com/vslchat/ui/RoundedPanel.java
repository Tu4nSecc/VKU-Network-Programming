package com.vslchat.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * JPanel tùy chỉnh với các góc bo tròn.
 */
public class RoundedPanel extends JPanel {
    private int radius;
    private Color bgColor;

    public RoundedPanel(int radius, Color bgColor) {
        this.radius = radius;
        this.bgColor = bgColor;
        setOpaque(false); // Quan trọng: Tắt nền mặc định của JPanel
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Tạo hình chữ nhật bo tròn
        RoundRectangle2D roundedRectangle = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, radius, radius);

        // Vẽ nền
        g2.setColor(bgColor);
        g2.fill(roundedRectangle);

        // Vẽ viền (tùy chọn)
        // g2.setColor(bgColor.darker());
        // g2.draw(roundedRectangle);

        g2.dispose();
    }
}