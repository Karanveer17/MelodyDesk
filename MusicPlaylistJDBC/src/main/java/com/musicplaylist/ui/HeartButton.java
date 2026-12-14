package com.musicplaylist.ui;

import com.musicplaylist.util.AppTheme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;

/**
 * Clickable vector heart-shaped button that turns red when liked.
 */
public class HeartButton extends JButton {
    private static final Color LIKED_RED = new Color(230, 45, 68);
    private static final Color LIKED_RED_HOVER = new Color(255, 70, 92);

    private boolean liked = false;
    private boolean hovering = false;

    public HeartButton() {
        setPreferredSize(new Dimension(36, 36));
        setMinimumSize(new Dimension(36, 36));
        setMaximumSize(new Dimension(36, 36));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText("Add to Liked Songs");

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                repaint();
            }
        });
    }

    public boolean isLiked() {
        return liked;
    }

    public void setLiked(boolean liked) {
        this.liked = liked;
        setToolTipText(liked ? "Remove from Liked Songs" : "Add to Liked Songs");
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int cx = w / 2;
        int cy = h / 2;

        if (hovering) {
            g2.setColor(AppTheme.isDarkMode() ? new Color(48, 48, 48) : new Color(225, 228, 236));
            g2.fillOval(cx - 16, cy - 16, 32, 32);
        }

        // Vector heart centered at (cx, cy)
        double s = 9.5;
        double topY = cy - 2.0;
        Path2D heart = new Path2D.Double();
        heart.moveTo(cx, topY + s * 0.9);
        heart.curveTo(cx - s * 1.15, topY + s * 0.25, cx - s * 1.1, topY - s * 0.75, cx - s * 0.48, topY - s * 0.75);
        heart.curveTo(cx - s * 0.15, topY - s * 0.75, cx, topY - s * 0.4, cx, topY - s * 0.25);
        heart.curveTo(cx, topY - s * 0.4, cx + s * 0.15, topY - s * 0.75, cx + s * 0.48, topY - s * 0.75);
        heart.curveTo(cx + s * 1.1, topY - s * 0.75, cx + s * 1.15, topY + s * 0.25, cx, topY + s * 0.9);
        heart.closePath();

        if (liked) {
            Color red = hovering ? LIKED_RED_HOVER : LIKED_RED;
            g2.setColor(red);
            g2.fill(heart);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(heart);
        } else {
            g2.setColor(hovering ? AppTheme.TEXT_PRIMARY : AppTheme.TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(heart);
        }

        g2.dispose();
    }
}
