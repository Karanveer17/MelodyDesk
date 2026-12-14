package com.musicplaylist.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class ModeButton extends JButton {
    private boolean active = false;
    private final String label;
    private boolean hovering = false;

    public ModeButton(String label, String tooltip) {
        this.label = label;
        setToolTipText(tooltip);
        setPreferredSize(new Dimension(38, 38));
        setMinimumSize(new Dimension(38, 38));
        setMaximumSize(new Dimension(38, 38));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                repaint();
            }

            public void mouseExited(MouseEvent e) {
                hovering = false;
                repaint();
            }
        });
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        if (hovering) {
            g2.setColor(com.musicplaylist.util.AppTheme.isDarkMode() ? new Color(45, 45, 45) : new Color(224, 228, 236));
            g2.fillOval(cx - 15, cy - 15, 30, 30);
        }

        g2.setColor(active ? new Color(29, 185, 84) : (hovering ? com.musicplaylist.util.AppTheme.TEXT_PRIMARY : com.musicplaylist.util.AppTheme.TEXT_MUTED));
        g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, 17));
        FontMetrics fm = g2.getFontMetrics();
        int tx = cx - fm.stringWidth(label) / 2;
        int ty = cy + fm.getAscent() / 2 - 2;
        g2.drawString(label, tx, ty);

        if (active) {
            g2.setColor(new Color(29, 185, 84));
            g2.fillOval(cx - 2, getHeight() - 6, 4, 4);
        }

        g2.dispose();
    }
}
