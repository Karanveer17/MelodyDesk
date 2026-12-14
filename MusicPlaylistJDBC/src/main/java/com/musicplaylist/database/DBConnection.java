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
                        "is_favorite TINYINT NOT NULL DEFAULT 0," +
                        "mood VARCHAR(50) NULL," +
                        "lyrics TEXT NULL)");
                try (java.sql.ResultSet colRs = c.getMetaData().getColumns(null, c.getCatalog(), "songs", "lyrics")) {
                    if (!colRs.next()) {
                        s.executeUpdate("ALTER TABLE songs ADD COLUMN lyrics TEXT NULL");
                    }
                }
                try (java.sql.ResultSet colRs = c.getMetaData().getColumns(null, c.getCatalog(), "songs", "is_favorite")) {
                    if (!colRs.next()) {
                        s.executeUpdate("ALTER TABLE songs ADD COLUMN is_favorite TINYINT NOT NULL DEFAULT 0");
                    }
                }
                try (java.sql.ResultSet colRs = c.getMetaData().getColumns(null, c.getCatalog(), "songs", "mood")) {
                    if (!colRs.next()) {
                        s.executeUpdate("ALTER TABLE songs ADD COLUMN mood VARCHAR(50) NULL");
                    }
                }
                s.executeUpdate("CREATE TABLE IF NOT EXISTS users (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY," +
                        "username VARCHAR(60) NOT NULL UNIQUE," +
                        "display_name VARCHAR(100) NOT NULL," +
                        "password_hash VARCHAR(128) NOT NULL," +
                        "salt VARCHAR(64) NOT NULL," +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS playlists (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY," +
                        "user_id INT NULL," +
                        "name VARCHAR(100) NOT NULL," +
                        "UNIQUE KEY uq_playlists_user_name (user_id, name)," +
                        "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)");
                try (java.sql.ResultSet colRs = c.getMetaData().getColumns(null, c.getCatalog(), "playlists", "user_id")) {
                    if (!colRs.next()) {
                        s.executeUpdate("ALTER TABLE playlists ADD COLUMN user_id INT NULL");
                        try {
                            // Drop old global UNIQUE constraint on playlists.name if present
                            String oldIdx = null;
                            try (java.sql.ResultSet idxRs = s.executeQuery("SHOW INDEX FROM playlists WHERE Column_name='name' AND Non_unique=0")) {
                                while (idxRs.next()) {
                                    String keyName = idxRs.getString("Key_name");
                                    if (!"PRIMARY".equalsIgnoreCase(keyName) && !"uq_playlists_user_name".equalsIgnoreCase(keyName)) {
                                        oldIdx = keyName;
                                        break;
                                    }
                                }
                            }
                            if (oldIdx != null) {
                                s.executeUpdate("ALTER TABLE playlists DROP INDEX `" + oldIdx + "`");
                            }
                        } catch (Exception ignored) {
                        }
                        try {
                            s.executeUpdate("ALTER TABLE playlists ADD UNIQUE KEY uq_playlists_user_name (user_id, name)");
                        } catch (Exception ignored) {
                        }
                        try {
                            s.executeUpdate("ALTER TABLE playlists ADD CONSTRAINT fk_playlists_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE");
                        } catch (Exception ignored) {
                        }
                    }
                }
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

                // Remove English, extra, and first 4 seeded songs
                s.executeUpdate("""
                    DELETE FROM songs WHERE (title, artist) IN (
                     ('Blinding Lights', 'The Weeknd'),
                     ('Shape of You', 'Ed Sheeran'),
                     ('Levitating', 'Dua Lipa'),
                     ('Perfect', 'Ed Sheeran'),
                     ('Believer', 'Imagine Dragons'),
                     ('Starboy', 'The Weeknd'),
                     ('As It Was', 'Harry Styles'),
                     ('Heat Waves', 'Glass Animals'),
                     ('Night Changes', 'One Direction'),
                     ('Senorita', 'Shawn Mendes'),
                     ('Counting Stars', 'OneRepublic'),
                     ('Save Your Tears', 'The Weeknd'),
                     ('Stay', 'The Kid LAROI'),
                     ('Watermelon Sugar', 'Harry Styles'),
                     ('Bad Guy', 'Billie Eilish'),
                     ('Flowers', 'Miley Cyrus'),
                     ('Viva La Vida', 'Coldplay'),
                     ('Ghungroo', 'Arijit Singh'),
                     ('Tera Ban Jaunga', 'Akhil Sachdeva'),
                     ('Pasoori Nu', 'Arijit Singh'),
                     ('Illuminati', 'Sushin Shyam'),
                     ('Ve Kamleya', 'Arijit Singh'),
                     ('Admiring You', 'Karan Aujla'),
                     ('Insane', 'AP Dhillon'),
                     ('With You', 'AP Dhillon'),
                     ('Kesariya', 'Arijit Singh'),
                     ('Tum Hi Ho', 'Arijit Singh'),
                     ('Chaleya', 'Arijit Singh'),
                     ('Apna Bana Le', 'Arijit Singh')
                    )
                """);

                // Seed the 20 songs if not already present
                s.executeUpdate("""
                    INSERT INTO songs(title, artist, album, duration) SELECT seed.title, seed.artist, seed.album, seed.duration FROM (
                     SELECT 'Heeriye' title, 'Jasleen Royal' artist, 'Heeriye' album, 194 duration UNION ALL
                     SELECT 'Excuses', 'AP Dhillon', 'Hidden Gems', 176 UNION ALL
                     SELECT 'Brown Munde', 'AP Dhillon', 'Brown Munde', 255 UNION ALL
                     SELECT 'Lover', 'Diljit Dosanjh', 'MoonChild Era', 190 UNION ALL
                     SELECT 'Hass Hass', 'Diljit Dosanjh', 'Hass Hass', 160 UNION ALL
                     SELECT 'GOAT', 'Diljit Dosanjh', 'G.O.A.T.', 223 UNION ALL
                     SELECT 'Lemonade', 'Diljit Dosanjh', 'Drive Thru', 174 UNION ALL
                     SELECT 'Softly', 'Karan Aujla', 'Making Memories', 155 UNION ALL
                     SELECT 'Winning Speech', 'Karan Aujla', 'Four Me', 213 UNION ALL
                     SELECT 'Raataan Lambiyan', 'Jubin Nautiyal', 'Shershaah', 230 UNION ALL
                     SELECT 'Pehle Bhi Main', 'Vishal Mishra', 'Animal', 250 UNION ALL
                     SELECT 'Ghost', 'Cheema Y', 'Area 51', 148 UNION ALL
                     SELECT 'Brownie', 'Cheema Y', 'Area 51', 120 UNION ALL
                     SELECT 'Not Sure', 'Cheema Y', 'Not Sure', 156 UNION ALL
                     SELECT 'Cheema Y Intro', 'Cheema Y', 'ANYWAY', 158 UNION ALL
                     SELECT 'LOA', 'Cheema Y', 'Area 51', 154 UNION ALL
                     SELECT 'Ashke', 'Karan Aujla', 'AUJLA SZN 1', 218 UNION ALL
                     SELECT 'Rap Killa', 'Karan Aujla', 'AUJLA SZN 1', 246 UNION ALL
                     SELECT 'I''ma Do My Thing', 'Karan Aujla', 'P-POP CULTURE', 193 UNION ALL
                     SELECT 'Never Left', 'Shubh', 'Never Left', 205
                    ) seed WHERE NOT EXISTS(SELECT 1 FROM songs s WHERE s.title=seed.title AND s.artist=seed.artist)
                """);

                // Seed requested Hindi & Punjabi classics/hits with moods if not already present
                s.executeUpdate("""
                    INSERT INTO songs(title, artist, album, duration, mood) SELECT seed.title, seed.artist, seed.album, seed.duration, seed.mood FROM (
                     SELECT 'Apa Fer Milange' title, 'Savi Kahlon' artist, 'Apa Fer Milaange' album, 255 duration, 'Sad' mood UNION ALL
                     SELECT 'Alfaaz', 'Alfaaz', 'Alfaaz', 209, 'Nostalgic' UNION ALL
                     SELECT 'Haule Haule', 'Sukhwinder Singh', 'Rab Ne Bana Di Jodi', 263, 'Happy' UNION ALL
                     SELECT 'Jeene Laga Hoon', 'Atif Aslam & Shreya Ghoshal', 'Ramaiya Vastavaiya', 236, 'Happy' UNION ALL
                     SELECT 'Ranjha', 'B Praak & Jasleen Royal', 'Shershaah', 288, 'Sad' UNION ALL
                     SELECT 'Saiyaara', 'Faheem Abdullah & Arslan Nizami', 'Saiyaara', 370, 'Sad' UNION ALL
                     SELECT 'Kangna', 'Dr Zeus', 'Unda Da Influence', 210, 'Nostalgic' UNION ALL
                     SELECT 'Chahun Main Ya Naa', 'Arijit Singh & Palak Muchhal', 'Aashiqui 2', 304, 'Romantic' UNION ALL
                     SELECT 'Acchi Lagti Ho', 'Udit Narayan & Kavita Krishnamurthy', 'Kuch Naa Kaho', 378, 'Nostalgic' UNION ALL
                     SELECT 'Tera Yaar Hoon Main', 'Arijit Singh', 'Sonu Ke Titu Ki Sweety', 264, 'Sad' UNION ALL
                     SELECT 'Ye Vaada Raha', 'Kishore Kumar & Asha Bhosle', 'Yeh Vaada Raha', 285, 'Nostalgic' UNION ALL
                     SELECT 'Dil To Pagal Hai', 'Lata Mangeshkar & Udit Narayan', 'Dil To Pagal Hai', 330, 'Nostalgic' UNION ALL
                     SELECT 'Chura Liya Hai Tumne Jo Dil Ko', 'Asha Bhosle & Mohammed Rafi', 'Yaadon Ki Baaraat', 330, 'Nostalgic' UNION ALL
                     SELECT 'Tum Se Hi', 'Mohit Chauhan', 'Jab We Met', 321, 'Romantic'
                    ) seed WHERE NOT EXISTS(SELECT 1 FROM songs s WHERE s.title=seed.title AND s.artist=seed.artist)
                """);

                // Assign all 34 library songs to their curated moods
                s.executeUpdate("UPDATE songs SET mood='Happy' WHERE LOWER(title) IN ('hass hass','lemonade','ashke','haule haule','jeene laga hoon')");
                s.executeUpdate("UPDATE songs SET mood='Sad' WHERE LOWER(title) IN ('excuses','apa fer milange','ranjha','saiyaara','tera yaar hoon main')");
                s.executeUpdate("UPDATE songs SET mood='Energetic' WHERE LOWER(title) IN ('winning speech','goat','ghost','brownie','not sure','cheema y intro','loa','rap killa','i''ma do my thing','never left','brown munde')");
                s.executeUpdate("UPDATE songs SET mood='Romantic' WHERE LOWER(title) IN ('lover','pehle bhi main','softly','raataan lambiyan','heeriye','chahun main ya naa','tum se hi')");
                s.executeUpdate("UPDATE songs SET mood='Nostalgic' WHERE LOWER(title) IN ('alfaaz','dil to pagal hai','chura liya hai tumne jo dil ko','kangna','acchi lagti ho','ye vaada raha')");
            }
        } catch (Exception ex) {
            System.err.println("Database initialization notice: " + ex.getMessage());
        }
    }
}
