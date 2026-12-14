package com.musicplaylist.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class NavButton extends JButton {
    private final boolean isNext;
    private boolean hovering = false;

    public NavButton(boolean isNext) {
        this.isNext = isNext;
        setPreferredSize(new Dimension(38, 38));
        setMinimumSize(new Dimension(38, 38));
        setMaximumSize(new Dimension(38, 38));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText(isNext ? "Next Song" : "Previous Song");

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

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        if (hovering) {
            g2.setColor(com.musicplaylist.util.AppTheme.isDarkMode() ? new Color(55, 55, 55) : new Color(224, 228, 236));
            g2.fillOval(cx - 16, cy - 16, 32, 32);
        }

        g2.setColor(hovering ? com.musicplaylist.util.AppTheme.TEXT_PRIMARY : com.musicplaylist.util.AppTheme.TEXT_MUTED);

        int h = 14;
        int barW = 3;

        if (isNext) {
            Polygon triangle = new Polygon();
            triangle.addPoint(cx - 7, cy - h / 2);
            triangle.addPoint(cx + 3, cy);
            triangle.addPoint(cx - 7, cy + h / 2);
            g2.fillPolygon(triangle);
            g2.fillRoundRect(cx + 4, cy - h / 2, barW, h, 1, 1);
        } else {
            g2.fillRoundRect(cx - 7, cy - h / 2, barW, h, 1, 1);
            Polygon triangle = new Polygon();
            triangle.addPoint(cx + 7, cy - h / 2);
            triangle.addPoint(cx - 3, cy);
            triangle.addPoint(cx + 7, cy + h / 2);
            g2.fillPolygon(triangle);
        }

        g2.dispose();
    }
}
