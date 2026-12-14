package com.musicplaylist.ui;

import com.musicplaylist.util.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom Swing renderers and gradient components inspired by Apple Music & Spotify.
 */
public final class AppleSpotifyUI {
    private AppleSpotifyUI() {}

    public static Color moodColor(String mood) {
        if (mood == null) return AppTheme.TEXT_MUTED;
        switch (mood.trim().toLowerCase()) {
            case "happy":
                return new Color(245, 190, 50);
            case "sad":
                return new Color(75, 145, 235);
            case "energetic":
                return new Color(255, 120, 55);
            case "romantic":
                return new Color(235, 75, 130);
            case "nostalgic":
                return new Color(165, 115, 240);
            default:
                return AppTheme.TEXT_MUTED;
        }
    }

    /**
     * Rounded gradient album artwork tile for the bottom-left player bar.
     */
    public static class AlbumArtPanel extends JPanel {
        private Color c1 = new Color(36, 130, 72);
        private Color c2 = new Color(24, 34, 48);
        private String glyph = "♫";

        public AlbumArtPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(56, 56));
            setMinimumSize(new Dimension(56, 56));
            setMaximumSize(new Dimension(56, 56));
        }

        public void updateForTrack(String title, String mood) {
            if (mood != null && !mood.isBlank()) {
                c1 = moodColor(mood).darker();
                c2 = new Color(22, 22, 32);
            } else if (title != null && !title.isBlank()) {
                int hash = Math.abs(title.hashCode());
                Color[] starts = {
                        new Color(29, 140, 75),
                        new Color(210, 40, 75),
                        new Color(88, 65, 185),
                        new Color(30, 115, 190),
                        new Color(195, 95, 45)
                };
                c1 = starts[hash % starts.length];
                c2 = new Color(20, 20, 30);
            } else {
                c1 = new Color(40, 40, 54);
                c2 = new Color(22, 22, 30);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
            g2.setColor(new Color(255, 255, 255, 45));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 14, 14));

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, 22));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(glyph, (w - fm.stringWidth(glyph)) / 2, (h + fm.getAscent()) / 2 - 3);
            g2.dispose();
        }
    }

    /**
     * Rounded gradient banner at the top of the music list (Spotify/Apple Music header style).
     */
    public static class HeroBannerPanel extends JPanel {
        private Color gradStart = new Color(22, 92, 52);
        private Color gradEnd = new Color(18, 18, 26);
        private final JLabel badgeIcon = new JLabel("♫");
        private final JLabel eyebrowLabel = new JLabel("LIBRARY");
        private final JLabel titleLabel = new JLabel("All Songs");
        private final JLabel subtitleLabel = new JLabel("0 songs");

        public HeroBannerPanel(Runnable onPlayAll) {
            setOpaque(false);
            setLayout(new BorderLayout(16, 0));
            setBorder(new EmptyBorder(14, 20, 14, 20));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
            setPreferredSize(new Dimension(0, 92));

            JPanel iconBox = new JPanel(new GridBagLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 26));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(new Color(255, 255, 255, 50));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                    g2.dispose();
                }
            };
            iconBox.setOpaque(false);
            iconBox.setPreferredSize(new Dimension(58, 58));
            badgeIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
            badgeIcon.setForeground(Color.WHITE);
            iconBox.add(badgeIcon);

            JPanel textStack = new JPanel();
            textStack.setOpaque(false);
            textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));

            eyebrowLabel.setForeground(new Color(225, 225, 235));
            eyebrowLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
            subtitleLabel.setForeground(new Color(215, 215, 228));
            subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            textStack.add(eyebrowLabel);
            textStack.add(Box.createVerticalStrut(2));
            textStack.add(titleLabel);
            textStack.add(Box.createVerticalStrut(2));
            textStack.add(subtitleLabel);

            JPanel leftCluster = new JPanel(new BorderLayout(14, 0));
            leftCluster.setOpaque(false);
            leftCluster.add(iconBox, BorderLayout.WEST);
            leftCluster.add(textStack, BorderLayout.CENTER);
            add(leftCluster, BorderLayout.CENTER);

            ModernButton playAllBtn = new ModernButton(
                    "▶  Play All",
                    AppTheme.SPOTIFY_GREEN,
                    AppTheme.SPOTIFY_GREEN_HOVER,
                    Color.BLACK,
                    null,
                    18
            );
            playAllBtn.setBorder(new EmptyBorder(9, 18, 9, 18));
            playAllBtn.addActionListener(e -> onPlayAll.run());
            JPanel rightWrap = new JPanel(new GridBagLayout());
            rightWrap.setOpaque(false);
            rightWrap.add(playAllBtn);
            add(rightWrap, BorderLayout.EAST);
        }

        public void updateBanner(String icon, String eyebrow, String title, String subtitle, Color start, Color end) {
            badgeIcon.setText(icon);
            eyebrowLabel.setText(eyebrow);
            titleLabel.setText(title);
            subtitleLabel.setText(subtitle);
            this.gradStart = start;
            this.gradEnd = end;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, gradStart, w, h, gradEnd));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 18, 18));
            g2.setColor(new Color(255, 255, 255, 28));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 18, 18));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Sleek dark scrollbar matching Spotify/Apple Music aesthetic.
     */
    public static class ModernScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            this.thumbColor = new Color(64, 64, 80);
            this.trackColor = AppTheme.BG_MAIN;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(AppTheme.BG_MAIN);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color baseThumb = AppTheme.isDarkMode() ? new Color(64, 64, 80) : new Color(175, 180, 195);
            Color dragThumb = AppTheme.isDarkMode() ? new Color(110, 110, 130) : new Color(130, 136, 152);
            g2.setColor(isDragging ? dragThumb : baseThumb);
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2, thumbBounds.width - 4, thumbBounds.height - 4, 8, 8);
            g2.dispose();
        }
    }

    /**
     * Custom table cell renderer with zebra striping and active playing highlight.
     */
    public static class TrackCellRenderer extends DefaultTableCellRenderer {
        private int playingModelRow = -1;

        public void setPlayingModelRow(int row) {
            this.playingModelRow = row;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            boolean isPlayingRow = (modelRow == playingModelRow);

            setBorder(new EmptyBorder(0, 10, 0, 10));
            if (isSelected) {
                setBackground(AppTheme.isDarkMode() ? new Color(36, 56, 44) : new Color(216, 240, 224));
            } else if (isPlayingRow) {
                setBackground(AppTheme.isDarkMode() ? new Color(26, 48, 36) : new Color(224, 245, 232));
            } else {
                Color alt = AppTheme.isDarkMode() ? new Color(21, 21, 27) : new Color(238, 240, 246);
                setBackground(row % 2 == 0 ? AppTheme.BG_MAIN : alt);
            }

            if (column == 0 || column == 4) {
                setHorizontalAlignment(SwingConstants.CENTER);
            } else {
                setHorizontalAlignment(SwingConstants.LEFT);
            }

            if (isPlayingRow && (column == 0 || column == 1)) {
                setForeground(AppTheme.isDarkMode() ? AppTheme.SPOTIFY_GREEN : new Color(16, 132, 56));
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                if (column == 0) {
                    setText("▶");
                }
            } else if (column == 1) {
                setForeground(AppTheme.TEXT_PRIMARY);
                setFont(new Font("Segoe UI", Font.BOLD, 13));
            } else {
                setForeground(isSelected ? AppTheme.TEXT_PRIMARY : AppTheme.TEXT_MUTED);
                setFont(new Font("Segoe UI", Font.PLAIN, 13));
            }

            return this;
        }
    }
}
