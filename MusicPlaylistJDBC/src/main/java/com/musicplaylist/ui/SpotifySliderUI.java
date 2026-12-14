package com.musicplaylist.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class SpotifySliderUI extends BasicSliderUI {
    private final Color trackColor;
    private final Color progressColor;
    private boolean hovering = false;

    public SpotifySliderUI(JSlider b, Color trackColor, Color progressColor) {
        super(b);
        this.trackColor = trackColor;
        this.progressColor = progressColor;
        b.setOpaque(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                b.repaint();
            }

            public void mouseExited(MouseEvent e) {
                hovering = false;
                b.repaint();
            }

            public void mousePressed(MouseEvent e) {
                int pos = e.getX();
                int val = valueForXPosition(pos);
                b.setValue(val);
            }
        });
    }

    @Override
    protected Dimension getThumbSize() {
        return new Dimension(12, 12);
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Rectangle t = trackRect;
        int trackHeight = 4;
        int y = t.y + (t.height - trackHeight) / 2;

        g2.setColor(com.musicplaylist.util.AppTheme.SLIDER_TRACK);
        g2.fillRoundRect(t.x, y, t.width, trackHeight, 4, 4);

        int fillWidth = thumbRect.x + thumbRect.width / 2 - t.x;
        if (fillWidth > 0) {
            g2.setColor(hovering ? new Color(30, 215, 96) : (progressColor == com.musicplaylist.util.AppTheme.SPOTIFY_GREEN ? progressColor : com.musicplaylist.util.AppTheme.TEXT_PRIMARY));
            g2.fillRoundRect(t.x, y, Math.min(fillWidth, t.width), trackHeight, 4, 4);
        }
        g2.dispose();
    }

    @Override
    public void paintThumb(Graphics g) {
        if (hovering || slider.getValueIsAdjusting()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(com.musicplaylist.util.AppTheme.isDarkMode() ? Color.WHITE : com.musicplaylist.util.AppTheme.TEXT_PRIMARY);
            int y = thumbRect.y + (thumbRect.height - 12) / 2;
            g2.fillOval(thumbRect.x, y, 12, 12);
            g2.dispose();
        }
    }
}
