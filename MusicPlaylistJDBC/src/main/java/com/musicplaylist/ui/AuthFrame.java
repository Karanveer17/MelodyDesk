package com.musicplaylist.ui;

import com.musicplaylist.model.User;
import com.musicplaylist.service.AuthService;
import com.musicplaylist.util.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Apple Music & Spotify inspired authentication window shown before the player opens.
 */
public class AuthFrame extends JFrame {

    private final AuthService authService = new AuthService();

    private boolean registerMode = false;
    private final JTextField usernameField = createStyledTextField();
    private final JTextField displayNameField = createStyledTextField();
    private final JPasswordField passwordField = createStyledPasswordField();
    private final JPasswordField confirmPasswordField = createStyledPasswordField();

    private final JPanel displayNameGroup = new JPanel(new BorderLayout(0, 6));
    private final JPanel confirmPasswordGroup = new JPanel(new BorderLayout(0, 6));
    private final JLabel feedbackLabel = new JLabel(" ");
    private final JButton signInTabBtn = createTabButton("Sign In");
    private final JButton registerTabBtn = createTabButton("Create Account");
    private final JButton submitBtn = new JButton("Sign In");

    public AuthFrame() {
        super("MelodyDesk — Sign In");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 620);
        setMinimumSize(new Dimension(760, 560));
        setLocationRelativeTo(null);

        authService.ensureDefaultDemoUser();

        // Ambient gradient background inspired by Apple Music & Spotify
        JPanel backdrop = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                GradientPaint base = new GradientPaint(0, 0, new Color(11, 11, 16), w, h, new Color(20, 14, 24));
                g2.setPaint(base);
                g2.fillRect(0, 0, w, h);

                // Subtle Apple Music crimson glow (top-left)
                RadialGradientPaint appleGlow = new RadialGradientPaint(
                        w * 0.2f, h * 0.2f, Math.max(w, h) * 0.45f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(250, 36, 60, 48), new Color(250, 36, 60, 0)}
                );
                g2.setPaint(appleGlow);
                g2.fillRect(0, 0, w, h);

                // Subtle Spotify green glow (bottom-right)
                RadialGradientPaint spotifyGlow = new RadialGradientPaint(
                        w * 0.82f, h * 0.82f, Math.max(w, h) * 0.45f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(29, 185, 84, 42), new Color(29, 185, 84, 0)}
                );
                g2.setPaint(spotifyGlow);
                g2.fillRect(0, 0, w, h);

                g2.dispose();
            }
        };

        // Rounded glassmorphic auth card
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(new Color(22, 22, 29, 242));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));
                g2.setColor(new Color(58, 58, 76));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 24, 24));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 34, 26, 34));
        card.setPreferredSize(new Dimension(430, 520));

        // Brand emblem + title
        JPanel emblem = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, AppTheme.APPLE_RED, getWidth(), getHeight(), AppTheme.SPOTIFY_GREEN);
                g2.setPaint(gp);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, 24));
                FontMetrics fm = g2.getFontMetrics();
                String s = "♫";
                g2.drawString(s, (getWidth() - fm.stringWidth(s)) / 2, (getHeight() + fm.getAscent()) / 2 - 4);
                g2.dispose();
            }
        };
        emblem.setOpaque(false);
        emblem.setPreferredSize(new Dimension(54, 54));
        emblem.setMaximumSize(new Dimension(54, 54));
        emblem.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(emblem);
        card.add(Box.createVerticalStrut(12));

        JLabel title = new JLabel("MelodyDesk");
        title.setForeground(AppTheme.TEXT_PRIMARY);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        JLabel subtitle = new JLabel("Sign in to access your music, moods & playlists");
        subtitle.setForeground(AppTheme.TEXT_MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(18));

        // Pill tab switcher (Sign In | Create Account)
        JPanel tabStrip = new JPanel(new GridLayout(1, 2, 6, 0));
        tabStrip.setBackground(new Color(14, 14, 19));
        tabStrip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(45, 45, 58), 1),
                new EmptyBorder(4, 4, 4, 4)
        ));
        tabStrip.setMaximumSize(new Dimension(360, 42));
        tabStrip.setAlignmentX(Component.CENTER_ALIGNMENT);

        signInTabBtn.addActionListener(e -> setMode(false));
        registerTabBtn.addActionListener(e -> setMode(true));
        tabStrip.add(signInTabBtn);
        tabStrip.add(registerTabBtn);
        card.add(tabStrip);
        card.add(Box.createVerticalStrut(18));

        // Form fields
        card.add(buildFieldGroup("Username", usernameField));
        card.add(Box.createVerticalStrut(10));

        displayNameGroup.setOpaque(false);
        displayNameGroup.setMaximumSize(new Dimension(360, 62));
        displayNameGroup.setAlignmentX(Component.CENTER_ALIGNMENT);
        displayNameGroup.add(createFieldLabel("Display Name"), BorderLayout.NORTH);
        displayNameGroup.add(displayNameField, BorderLayout.CENTER);
        card.add(displayNameGroup);
        card.add(Box.createVerticalStrut(10));

        card.add(buildFieldGroup("Password", buildPasswordWithToggle(passwordField)));
        card.add(Box.createVerticalStrut(10));

        confirmPasswordGroup.setOpaque(false);
        confirmPasswordGroup.setMaximumSize(new Dimension(360, 62));
        confirmPasswordGroup.setAlignmentX(Component.CENTER_ALIGNMENT);
        confirmPasswordGroup.add(createFieldLabel("Confirm Password"), BorderLayout.NORTH);
        confirmPasswordGroup.add(buildPasswordWithToggle(confirmPasswordField), BorderLayout.CENTER);
        card.add(confirmPasswordGroup);
        card.add(Box.createVerticalStrut(10));

        feedbackLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        feedbackLabel.setForeground(AppTheme.APPLE_RED_HOVER);
        feedbackLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(feedbackLabel);
        card.add(Box.createVerticalStrut(10));

        // Gradient CTA Submit Button
        submitBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        submitBtn.setForeground(Color.WHITE);
        submitBtn.setFocusPainted(false);
        submitBtn.setBorderPainted(false);
        submitBtn.setContentAreaFilled(false);
        submitBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        submitBtn.setMaximumSize(new Dimension(360, 44));
        submitBtn.setPreferredSize(new Dimension(360, 44));
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        submitBtn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c1 = registerMode ? AppTheme.APPLE_RED : AppTheme.SPOTIFY_GREEN;
                Color c2 = registerMode ? new Color(205, 32, 95) : new Color(22, 148, 68);
                GradientPaint gp = new GradientPaint(0, 0, c1, c.getWidth(), c.getHeight(), c2);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 22, 22);
                g2.dispose();
                super.paint(g, c);
            }
        });
        submitBtn.addActionListener(e -> handleSubmit());
        card.add(submitBtn);
        card.add(Box.createVerticalStrut(14));

        JLabel demoHint = new JLabel("Demo login: demo / demo123  •  Or create a new account");
        demoHint.setForeground(new Color(125, 125, 145));
        demoHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        demoHint.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(demoHint);

        // Enter key submits from any field
        ActionListener enterAction = e -> handleSubmit();
        usernameField.addActionListener(enterAction);
        displayNameField.addActionListener(enterAction);
        passwordField.addActionListener(enterAction);
        confirmPasswordField.addActionListener(enterAction);

        backdrop.add(card);
        setContentPane(backdrop);

        setMode(false);
        SwingUtilities.invokeLater(() -> usernameField.requestFocusInWindow());
    }

    private void setMode(boolean register) {
        this.registerMode = register;
        displayNameGroup.setVisible(register);
        confirmPasswordGroup.setVisible(register);
        submitBtn.setText(register ? "Create Account & Enter" : "Sign In");
        feedbackLabel.setText(" ");

        signInTabBtn.setBackground(!register ? new Color(40, 40, 52) : new Color(14, 14, 19));
        signInTabBtn.setForeground(!register ? Color.WHITE : new Color(167, 167, 181));
        registerTabBtn.setBackground(register ? new Color(40, 40, 52) : new Color(14, 14, 19));
        registerTabBtn.setForeground(register ? Color.WHITE : new Color(167, 167, 181));

        submitBtn.repaint();
        revalidate();
        repaint();
    }

    private void handleSubmit() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        try {
            User user;
            if (registerMode) {
                String displayName = displayNameField.getText().trim();
                String confirm = new String(confirmPasswordField.getPassword());
                if (!password.equals(confirm)) {
                    showError("Passwords do not match.");
                    return;
                }
                user = authService.register(username, displayName, password);
            } else {
                user = authService.login(username, password);
            }

            if (user == null) {
                showError("Authentication failed. Please try again.");
                return;
            }

            MusicApp app = new MusicApp(user);
            dispose();
            app.setVisible(true);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Database error: " + ex.getMessage());
        }
    }

    private void showError(String msg) {
        feedbackLabel.setForeground(AppTheme.APPLE_RED_HOVER);
        feedbackLabel.setText(msg);
    }

    private static JPanel buildPasswordWithToggle(final JPasswordField pf) {
        final char defaultEcho = pf.getEchoChar() != 0 ? pf.getEchoChar() : '•';
        pf.setEchoChar(defaultEcho);
        pf.setBorder(new EmptyBorder(6, 12, 6, 6));

        final JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(new Color(14, 14, 19));
        wrapper.setPreferredSize(new Dimension(360, 38));
        wrapper.setBorder(BorderFactory.createLineBorder(new Color(52, 52, 68), 1));

        final JButton toggleBtn = new JButton("👁 Show");
        toggleBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        toggleBtn.setForeground(new Color(167, 167, 181));
        toggleBtn.setBackground(new Color(22, 22, 30));
        toggleBtn.setFocusPainted(false);
        toggleBtn.setBorderPainted(false);
        toggleBtn.setContentAreaFilled(true);
        toggleBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggleBtn.setBorder(new EmptyBorder(0, 10, 0, 10));
        toggleBtn.setToolTipText("Show or hide password");
        toggleBtn.addActionListener(new ActionListener() {
            private boolean visible = false;

            @Override
            public void actionPerformed(ActionEvent e) {
                visible = !visible;
                pf.setEchoChar(visible ? (char) 0 : defaultEcho);
                toggleBtn.setText(visible ? "🙈 Hide" : "👁 Show");
                toggleBtn.setForeground(visible ? AppTheme.SPOTIFY_GREEN : new Color(167, 167, 181));
            }
        });

        pf.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                wrapper.setBorder(BorderFactory.createLineBorder(AppTheme.SPOTIFY_GREEN, 1));
            }

            @Override
            public void focusLost(FocusEvent e) {
                wrapper.setBorder(BorderFactory.createLineBorder(new Color(52, 52, 68), 1));
            }
        });

        wrapper.add(pf, BorderLayout.CENTER);
        wrapper.add(toggleBtn, BorderLayout.EAST);
        return wrapper;
    }

    private static JPanel buildFieldGroup(String labelText, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(360, 62));
        p.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(createFieldLabel(labelText), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(new Color(167, 167, 181));
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        return lbl;
    }

    private static JTextField createStyledTextField() {
        JTextField tf = new JTextField();
        styleInput(tf);
        return tf;
    }

    private static JPasswordField createStyledPasswordField() {
        JPasswordField pf = new JPasswordField();
        styleInput(pf);
        return pf;
    }

    private static void styleInput(JTextField field) {
        field.setBackground(new Color(14, 14, 19));
        field.setForeground(Color.WHITE);
        field.setCaretColor(AppTheme.SPOTIFY_GREEN);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setPreferredSize(new Dimension(360, 38));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(52, 52, 68), 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(AppTheme.SPOTIFY_GREEN, 1),
                        new EmptyBorder(6, 12, 6, 12)
                ));
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(52, 52, 68), 1),
                        new EmptyBorder(6, 12, 6, 12)
                ));
            }
        });
    }

    private static JButton createTabButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }
}
