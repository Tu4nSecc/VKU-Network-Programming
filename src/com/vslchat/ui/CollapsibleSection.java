package com.vslchat.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class CollapsibleSection extends JPanel {
    private final JPanel body = new JPanel(new GridLayout(2,3,8,8));
    private boolean expanded = true;
    private final JLabel title;

    public CollapsibleSection(String text) {
        setLayout(new BorderLayout());
        setOpaque(false);
        title = new JLabel(text, SwingConstants.LEFT);
        title.setBorder(new EmptyBorder(8,12,8,12));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(245,245,247));
        header.add(title, BorderLayout.CENTER);
        header.setBorder(new MessageInputPanel.RoundedBorder(12));
        header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        header.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                setExpanded(!expanded);
            }
        });

        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10,2,4,2));
        // placeholder 6 ô ảnh/file bo tròn
        for (int i=0;i<6;i++) {
            JPanel ph = new JPanel();
            ph.setPreferredSize(new Dimension(84,84));
            ph.setBackground(Color.WHITE);
            ph.setBorder(new MessageInputPanel.RoundedBorder(16));
            body.add(ph);
        }

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    public void setExpanded(boolean ex) {
        expanded = ex;
        body.setVisible(ex);
        revalidate(); repaint();
    }

    public JPanel getBody() { return body; }
}
