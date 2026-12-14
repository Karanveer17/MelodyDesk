package com.musicplaylist.util;

import java.awt.Color;

public final class AppTheme {
    private AppTheme() {}

    private static boolean darkMode = true;

    public static Color BG_MAIN = new Color(16, 16, 20);
    public static Color BG_SIDEBAR = new Color(9, 9, 12);
    public static Color BG_PLAYER = new Color(22, 22, 29);
    public static Color CARD_BG = new Color(28, 28, 36);
    public static Color CARD_HOVER = new Color(40, 40, 52);
    public static Color CARD_BORDER = new Color(52, 52, 68);
    public static Color GRID_LINE = new Color(28, 28, 36);
    public static Color STATUS_BG = new Color(12, 12, 16);

    public static final Color SPOTIFY_GREEN = new Color(29, 185, 84);
    public static final Color SPOTIFY_GREEN_HOVER = new Color(30, 215, 96);
    public static final Color APPLE_RED = new Color(250, 36, 60);
    public static final Color APPLE_RED_HOVER = new Color(255, 59, 83);
    public static final Color DANGER_RED = new Color(220, 53, 69);
    public static final Color DANGER_RED_HOVER = new Color(235, 75, 90);

    public static Color TEXT_PRIMARY = Color.WHITE;
    public static Color TEXT_MUTED = new Color(167, 167, 181);
    public static Color SLIDER_TRACK = new Color(70, 70, 86);

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static void setDarkMode(boolean dark) {
        darkMode = dark;
        if (dark) {
            BG_MAIN = new Color(16, 16, 20);
            BG_SIDEBAR = new Color(9, 9, 12);
            BG_PLAYER = new Color(22, 22, 29);
            CARD_BG = new Color(28, 28, 36);
            CARD_HOVER = new Color(40, 40, 52);
            CARD_BORDER = new Color(52, 52, 68);
            GRID_LINE = new Color(28, 28, 36);
            STATUS_BG = new Color(12, 12, 16);
            TEXT_PRIMARY = Color.WHITE;
            TEXT_MUTED = new Color(167, 167, 181);
            SLIDER_TRACK = new Color(70, 70, 86);
        } else {
            BG_MAIN = new Color(245, 246, 250);
            BG_SIDEBAR = new Color(235, 237, 243);
            BG_PLAYER = new Color(255, 255, 255);
            CARD_BG = new Color(255, 255, 255);
            CARD_HOVER = new Color(228, 232, 240);
            CARD_BORDER = new Color(208, 213, 224);
            GRID_LINE = new Color(228, 231, 238);
            STATUS_BG = new Color(232, 234, 240);
            TEXT_PRIMARY = new Color(24, 26, 32);
            TEXT_MUTED = new Color(96, 102, 118);
            SLIDER_TRACK = new Color(196, 202, 214);
        }
    }
}
