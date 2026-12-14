package com.musicplaylist.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class ModernButton extends JButton {
    private Color normalBg;
    private Color hoverBg;
    private Color normalFg;
    private Color borderColor;
    private boolean hovering = false;
    private final int cornerRadius;

    public ModernButton(String text, Color normalBg, Color hoverBg, Color normalFg, Color borderColor, int cornerRadius) {
        super(text);
        this.normalBg = normalBg;
        this.hoverBg = hoverBg;
        this.normalFg = normalFg;
        this.borderColor = borderColor;
        this.cornerRadius = cornerRadius;

        setFont(new Font("Segoe UI", Font.BOLD, 12));
        setForeground(normalFg);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(7, 14, 7, 14));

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

    public void updateColors(Color normalBg, Color hoverBg, Color normalFg, Color borderColor) {
        this.normalBg = normalBg;
        this.hoverBg = hoverBg;
        this.normalFg = normalFg;
        this.borderColor = borderColor;
        setForeground(normalFg);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(hovering ? hoverBg : normalBg);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);

        if (borderColor != null) {
            g2.setColor(hovering ? borderColor.brighter() : borderColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, cornerRadius, cornerRadius);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
