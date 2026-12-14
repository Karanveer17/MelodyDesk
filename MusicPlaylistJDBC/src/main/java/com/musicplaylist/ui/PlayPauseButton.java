package com.musicplaylist.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class PlayPauseButton extends JButton {
    private boolean isPlaying = false;
    private boolean hovering = false;

    public PlayPauseButton() {
        setPreferredSize(new Dimension(44, 44));
        setMinimumSize(new Dimension(44, 44));
        setMaximumSize(new Dimension(44, 44));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText("Play / Pause");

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

    public void setPlaying(boolean playing) {
        this.isPlaying = playing;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int size = 40;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;

        g2.setColor(hovering ? new Color(30, 215, 96) : (com.musicplaylist.util.AppTheme.isDarkMode() ? Color.WHITE : new Color(29, 185, 84)));
        g2.fillOval(x, y, size, size);

        g2.setColor(com.musicplaylist.util.AppTheme.isDarkMode() ? Color.BLACK : Color.WHITE);

        if (!isPlaying) {
            int tx = x + size / 2;
            int ty = y + size / 2;
            int h = 16;
            Polygon triangle = new Polygon();
            triangle.addPoint(tx - 4, ty - h / 2);
            triangle.addPoint(tx + 8, ty);
            triangle.addPoint(tx - 4, ty + h / 2);
            g2.fillPolygon(triangle);
        } else {
            int barWidth = 4;
            int barHeight = 16;
            int cx = x + size / 2;
            int cy = y + size / 2 - barHeight / 2;
            g2.fillRoundRect(cx - 6, cy, barWidth, barHeight, 2, 2);
            g2.fillRoundRect(cx + 2, cy, barWidth, barHeight, 2, 2);
        }

        g2.dispose();
    }
}
