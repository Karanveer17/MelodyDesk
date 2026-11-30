package com.musicplaylist.database;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class DBConnection {

    public static final String CONFIG_FILE = "db.properties";
    private static String url = System.getenv().getOrDefault("MUSIC_DB_URL", "jdbc:mysql://localhost:3306/music_playlist");
    private static String user = System.getenv().getOrDefault("MUSIC_DB_USER", "root");
    private static String password = System.getenv().getOrDefault("MUSIC_DB_PASSWORD", "");

    public static String getUrl() {
        return url;
    }

    public static String getUser() {
        return user;
    }

    public static String getPassword() {
        return password;
    }

    public static void loadConfig() {
        String envPass = System.getenv("MUSIC_DB_PASSWORD");
        if (envPass != null && !envPass.isEmpty()) {
            password = envPass;
            return;
        }
        File file = new File(CONFIG_FILE);
        if (file.exists()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                Properties props = new Properties();
                props.load(fis);
                if (props.containsKey("db.password")) {
                    password = props.getProperty("db.password");
                }
                if (props.containsKey("db.user")) {
                    user = props.getProperty("db.user");
                }
                if (props.containsKey("db.url")) {
                    url = props.getProperty("db.url");
                }
            } catch (Exception ignored) {
            }
        }
    }

    public static void saveConfig(String pass) {
        try {
            Properties props = new Properties();
            props.setProperty("db.url", url);
            props.setProperty("db.user", user);
            props.setProperty("db.password", pass);
            try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
                props.store(fos, "MelodyDesk Database Configuration");
            }
        } catch (Exception ignored) {
        }
    }

    public static boolean testConnection() {
        try (Connection c = DriverManager.getConnection(url, user, password)) {
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public static boolean promptForPassword() {
        JPanel p = new JPanel(new GridLayout(0, 1, 6, 6));
        p.add(new JLabel("MySQL connection requires password for user '" + user + "'."));
        p.add(new JLabel("Enter your MySQL password:"));
        JPasswordField passField = new JPasswordField(18);
        p.add(passField);
        JCheckBox saveCheck = new JCheckBox("Remember password in db.properties (auto-login next time)", true);
        p.add(saveCheck);

        int res = JOptionPane.showConfirmDialog(null, p, "MySQL Database Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String entered = new String(passField.getPassword());
            password = entered;
            if (saveCheck.isSelected()) {
                saveConfig(entered);
            }
            return true;
        }
        return false;
    }

    public static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1045 || (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("access denied"))) {
                if (promptForPassword()) {
                    return DriverManager.getConnection(url, user, password);
                }
            }
            throw ex;
        }
    }

    // Alias for getConnection() for brevity
    public static Connection db() throws SQLException {
        return getConnection();
    }

    public static void ensureSchemaUpdates() {
        try {
            // Auto-create database if it does not exist
            try (Connection rootConn = DriverManager.getConnection("jdbc:mysql://localhost:3306/?allowPublicKeyRetrieval=true&useSSL=false", user, password);
                 Statement st = rootConn.createStatement()) {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS music_playlist CHARACTER SET utf8mb4");
            } catch (Exception ignored) {
            }

            // Auto-create tables if they do not exist
            try (Connection c = getConnection(); Statement s = c.createStatement()) {
                s.executeUpdate("CREATE TABLE IF NOT EXISTS songs (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY," +
                        "title VARCHAR(160) NOT NULL," +
                        "artist VARCHAR(160) NOT NULL," +
                        "album VARCHAR(160) NOT NULL," +
                        "duration INT NOT NULL," +
                        "audio_path VARCHAR(500) NULL," +
                        "is_favorite TINYINT NOT NULL DEFAULT 0)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS playlists (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY," +
                        "name VARCHAR(100) NOT NULL UNIQUE)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS playlist_songs (" +
                        "playlist_id INT NOT NULL," +
                        "song_id INT NOT NULL," +
                        "position INT NOT NULL DEFAULT 0," +
                        "PRIMARY KEY(playlist_id, song_id)," +
                        "FOREIGN KEY(playlist_id) REFERENCES playlists(id) ON DELETE CASCADE," +
                        "FOREIGN KEY(song_id) REFERENCES songs(id) ON DELETE CASCADE)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS play_history (" +
                        "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                        "song_id INT NOT NULL," +
                        "played_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                        "FOREIGN KEY(song_id) REFERENCES songs(id) ON DELETE CASCADE)");

                // As requested: delete the pre-made starter playlists so user has a fresh slate
                s.executeUpdate("DELETE FROM playlist_songs WHERE playlist_id IN (1, 2, 3)");
                s.executeUpdate("DELETE FROM playlists WHERE id IN (1, 2, 3)");

                // Seed the 40 real songs if not already present
                s.executeUpdate("""
                    INSERT INTO songs(title, artist, album, duration) SELECT seed.title, seed.artist, seed.album, seed.duration FROM (
                     SELECT 'Blinding Lights' title, 'The Weeknd' artist, 'After Hours' album, 200 duration UNION ALL
                     SELECT 'Shape of You', 'Ed Sheeran', 'Divide', 234 UNION ALL
                     SELECT 'Levitating', 'Dua Lipa', 'Future Nostalgia', 203 UNION ALL
                     SELECT 'Perfect', 'Ed Sheeran', 'Divide', 263 UNION ALL
                     SELECT 'Believer', 'Imagine Dragons', 'Evolve', 204 UNION ALL
                     SELECT 'Starboy', 'The Weeknd', 'Starboy', 230 UNION ALL
                     SELECT 'As It Was', 'Harry Styles', 'Harry''s House', 167 UNION ALL
                     SELECT 'Heat Waves', 'Glass Animals', 'Dreamland', 239 UNION ALL
                     SELECT 'Kesariya', 'Arijit Singh', 'Brahmastra', 268 UNION ALL
                     SELECT 'Tum Hi Ho', 'Arijit Singh', 'Aashiqui 2', 262 UNION ALL
                     SELECT 'Chaleya', 'Arijit Singh', 'Jawan', 200 UNION ALL
                     SELECT 'Apna Bana Le', 'Arijit Singh', 'Bhediya', 261 UNION ALL
                     SELECT 'Heeriye', 'Jasleen Royal', 'Heeriye', 194 UNION ALL
                     SELECT 'Excuses', 'AP Dhillon', 'Hidden Gems', 176 UNION ALL
                     SELECT 'Brown Munde', 'AP Dhillon', 'Brown Munde', 255 UNION ALL
                     SELECT 'Lover', 'Diljit Dosanjh', 'MoonChild Era', 190 UNION ALL
                     SELECT 'Hass Hass', 'Diljit Dosanjh', 'Hass Hass', 160 UNION ALL
                     SELECT 'Night Changes', 'One Direction', 'Four', 226 UNION ALL
                     SELECT 'Senorita', 'Shawn Mendes', 'Senorita', 191 UNION ALL
                     SELECT 'Counting Stars', 'OneRepublic', 'Native', 257 UNION ALL
                     SELECT 'Raataan Lambiyan', 'Jubin Nautiyal', 'Shershaah', 230 UNION ALL
                     SELECT 'Ghungroo', 'Arijit Singh', 'War', 302 UNION ALL
                     SELECT 'Tera Ban Jaunga', 'Akhil Sachdeva', 'Kabir Singh', 236 UNION ALL
                     SELECT 'Pasoori Nu', 'Arijit Singh', 'Satyaprem Ki Katha', 230 UNION ALL
                     SELECT 'Illuminati', 'Sushin Shyam', 'Aavesham', 193 UNION ALL
                     SELECT 'Ve Kamleya', 'Arijit Singh', 'Rocky Aur Rani Kii Prem Kahaani', 247 UNION ALL
                     SELECT 'Pehle Bhi Main', 'Vishal Mishra', 'Animal', 250 UNION ALL
                     SELECT 'Softly', 'Karan Aujla', 'Making Memories', 155 UNION ALL
                     SELECT 'Winning Speech', 'Karan Aujla', 'Four Me', 213 UNION ALL
                     SELECT 'Admiring You', 'Karan Aujla', 'Making Memories', 214 UNION ALL
                     SELECT 'GOAT', 'Diljit Dosanjh', 'G.O.A.T.', 223 UNION ALL
                     SELECT 'Lemonade', 'Diljit Dosanjh', 'Drive Thru', 174 UNION ALL
                     SELECT 'Insane', 'AP Dhillon', 'Insane', 206 UNION ALL
                     SELECT 'With You', 'AP Dhillon', 'With You', 154 UNION ALL
                     SELECT 'Save Your Tears', 'The Weeknd', 'After Hours', 215 UNION ALL
                     SELECT 'Stay', 'The Kid LAROI', 'F*CK LOVE 3', 141 UNION ALL
                     SELECT 'Watermelon Sugar', 'Harry Styles', 'Fine Line', 174 UNION ALL
                     SELECT 'Bad Guy', 'Billie Eilish', 'When We All Fall Asleep', 194 UNION ALL
                     SELECT 'Flowers', 'Miley Cyrus', 'Endless Summer Vacation', 200 UNION ALL
                     SELECT 'Viva La Vida', 'Coldplay', 'Viva La Vida', 242
                    ) seed WHERE NOT EXISTS(SELECT 1 FROM songs s WHERE s.title=seed.title AND s.artist=seed.artist)
                """);
            }
        } catch (Exception ex) {
            System.err.println("Database initialization notice: " + ex.getMessage());
        }
    }
}
