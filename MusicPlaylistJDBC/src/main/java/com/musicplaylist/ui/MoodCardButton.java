package com.musicplaylist.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Rich gradient card box representing a music mood (not a dropdown).
 */
public class MoodCardButton extends JButton {
    private final String emoji;
    private final String moodName;
    private final String tagline;
    private final Color gradStart;
    private final Color gradEnd;
    private final JLabel countLabel = new JLabel("0 songs");
    private boolean selected = false;
    private boolean hovering = false;

    public MoodCardButton(String emoji, String moodName, Color accentColor) {
        this(emoji, moodName, defaultTagline(moodName), accentColor, darken(accentColor, 0.36f));
    }

    public MoodCardButton(String emoji, String moodName, String tagline, Color gradStart, Color gradEnd) {
        this.emoji = emoji;
        this.moodName = moodName;
        this.tagline = tagline;
        this.gradStart = gradStart;
        this.gradEnd = gradEnd;

        setLayout(new BorderLayout(0, 4));
        setBorder(new EmptyBorder(12, 14, 12, 14));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(150, 98));

        JPanel topText = new JPanel();
        topText.setOpaque(false);
        topText.setLayout(new BoxLayout(topText, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(emoji + "  " + moodName);
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagLabel = new JLabel(tagline);
        tagLabel.setForeground(new Color(242, 242, 248, 220));
        tagLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        tagLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        topText.add(titleLabel);
        topText.add(Box.createVerticalStrut(3));
        topText.add(tagLabel);
        add(topText, BorderLayout.NORTH);

        countLabel.setForeground(Color.WHITE);
        countLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        add(countLabel, BorderLayout.SOUTH);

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

    private static String defaultTagline(String mood) {
        if (mood == null) return "Curated mix";
        switch (mood.toLowerCase()) {
            case "happy":
                return "Feel-good & upbeat";
            case "sad":
                return "Late night & mellow";
            case "energetic":
                return "High energy & hype";
            case "romantic":
                return "Warm & soulful";
            case "nostalgic":
                return "Throwbacks & memories";
            default:
                return "Curated mix";
        }
    }

    private static Color darken(Color c, float factor) {
        return new Color(
                Math.max(12, Math.round(c.getRed() * factor)),
                Math.max(12, Math.round(c.getGreen() * factor)),
                Math.max(18, Math.round(c.getBlue() * factor))
        );
    }

    public String getMoodName() {
        return moodName;
    }

    public void setSongCount(int count) {
        countLabel.setText(count == 1 ? "1 song" : count + " songs");
    }

    public void setSelectedMood(boolean selected) {
        this.selected = selected;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        Shape cardShape = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 16, 16);

        Color start = hovering || selected ? gradStart.brighter() : gradStart;
        Color end = hovering || selected ? gradEnd.brighter() : gradEnd;
        g2.setPaint(new GradientPaint(0, 0, start, w, h, end));
        g2.fill(cardShape);

        // Clip decorative elements inside rounded card
        Shape oldClip = g2.getClip();
        g2.setClip(cardShape);

        // Decorative translucent circles for atmospheric depth
        g2.setColor(new Color(255, 255, 255, hovering ? 34 : 22));
        g2.fillOval(w - 64, -18, 84, 84);
        g2.setColor(new Color(255, 255, 255, 14));
        g2.fillOval(w - 42, h - 42, 66, 66);

        // Watermark emoji on bottom-right
        g2.setColor(new Color(255, 255, 255, 55));
        g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 30));
        g2.drawString(emoji, w - 44, h - 14);

        // Pill backdrop behind count text on bottom-left
        g2.setColor(new Color(0, 0, 0, 68));
        g2.fillRoundRect(11, h - 30, 74, 20, 12, 12);

        g2.setClip(oldClip);

        // Outer border (bright white ring when selected)
        if (selected) {
            g2.setStroke(new BasicStroke(2.4f));
            g2.setColor(Color.WHITE);
            g2.draw(cardShape);
            g2.setColor(Color.WHITE);
            g2.fillOval(w - 18, 10, 8, 8);
        } else {
            g2.setStroke(new BasicStroke(1.1f));
            g2.setColor(new Color(255, 255, 255, hovering ? 120 : 48));
            g2.draw(cardShape);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
