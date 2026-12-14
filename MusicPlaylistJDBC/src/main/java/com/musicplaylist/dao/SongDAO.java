package com.musicplaylist.dao;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.model.Playlist;
import com.musicplaylist.model.Song;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SongDAO {

    private Song mapRow(ResultSet rs) throws SQLException {
        return new Song(
                rs.getInt(1),
                rs.getString(2),
                rs.getString(3),
                rs.getString(4),
                rs.getInt(5),
                rs.getString(6),
                rs.getInt(7) == 1,
                rs.getString(8)
        );
    }

    public List<Song> getSongs(boolean showingLibrary, Playlist activePlaylist, String searchText) throws SQLException {
        List<Song> songs = new LinkedList<>();
        String term = "%" + (searchText != null ? searchText.trim().toLowerCase(Locale.ROOT) : "") + "%";
        String sql;

        if (showingLibrary) {
            sql = "SELECT id, title, artist, album, duration, audio_path, is_favorite, mood FROM songs " +
                  "WHERE LOWER(title) LIKE ? OR LOWER(artist) LIKE ? OR LOWER(album) LIKE ? ORDER BY id";
        } else {
            if (activePlaylist == null) {
                return songs;
            }
            sql = "SELECT s.id, s.title, s.artist, s.album, s.duration, s.audio_path, s.is_favorite, s.mood FROM songs s " +
                  "JOIN playlist_songs ps ON s.id=ps.song_id WHERE ps.playlist_id=? " +
                  "AND (LOWER(s.title) LIKE ? OR LOWER(s.artist) LIKE ? OR LOWER(s.album) LIKE ?) ORDER BY ps.position, s.id";
        }

        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            int pos = 1;
            if (!showingLibrary) {
                ps.setInt(pos++, activePlaylist.id());
            }
            ps.setString(pos++, term);
            ps.setString(pos++, term);
            ps.setString(pos, term);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    songs.add(mapRow(rs));
                }
            }
        }
        return songs;
    }

    public List<Song> getLikedSongs(String searchText) throws SQLException {
        List<Song> songs = new LinkedList<>();
        String term = "%" + (searchText != null ? searchText.trim().toLowerCase(Locale.ROOT) : "") + "%";
        String sql = "SELECT id, title, artist, album, duration, audio_path, is_favorite, mood FROM songs " +
                     "WHERE is_favorite=1 AND (LOWER(title) LIKE ? OR LOWER(artist) LIKE ? OR LOWER(album) LIKE ?) ORDER BY id";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, term);
            ps.setString(2, term);
            ps.setString(3, term);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    songs.add(mapRow(rs));
                }
            }
        }
        return songs;
    }

    public List<Song> getSongsByMood(String mood, String searchText) throws SQLException {
        List<Song> songs = new LinkedList<>();
        if (mood == null || mood.isBlank()) {
            return songs;
        }
        String term = "%" + (searchText != null ? searchText.trim().toLowerCase(Locale.ROOT) : "") + "%";
        String sql = "SELECT id, title, artist, album, duration, audio_path, is_favorite, mood FROM songs " +
                     "WHERE LOWER(COALESCE(mood, '')) = LOWER(?) " +
                     "AND (LOWER(title) LIKE ? OR LOWER(artist) LIKE ? OR LOWER(album) LIKE ?) ORDER BY id";
        try (Connection c = DBConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, mood.trim());
            ps.setString(2, term);
            ps.setString(3, term);
            ps.setString(4, term);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    songs.add(mapRow(rs));
                }
            }
        }
        return songs;
    }

    public Map<String, Integer> getMoodCounts() throws SQLException {
        Map<String, Integer> counts = new HashMap<>();
        String sql = "SELECT LOWER(mood), COUNT(*) FROM songs WHERE mood IS NOT NULL AND TRIM(mood) <> '' GROUP BY LOWER(mood)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString(1), rs.getInt(2));
            }
        }
        return counts;
    }

    public int getLikedCount() throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM songs WHERE is_favorite=1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    public void setFavorite(int songId, boolean favorite) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE songs SET is_favorite=? WHERE id=?")) {
            ps.setInt(1, favorite ? 1 : 0);
            ps.setInt(2, songId);
            ps.executeUpdate();
        }
    }

    public void updateMood(int songId, String mood) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE songs SET mood=? WHERE id=?")) {
            if (mood == null || mood.isBlank()) {
                ps.setNull(1, java.sql.Types.VARCHAR);
            } else {
                ps.setString(1, mood.trim());
            }
            ps.setInt(2, songId);
            ps.executeUpdate();
        }
    }

    public void addSong(String title, String artist, String album, int duration) throws SQLException {
        addSong(title, artist, album, duration, null);
    }

    public void addSong(String title, String artist, String album, int duration, String mood) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO songs(title,artist,album,duration,mood) VALUES(?,?,?,?,?)")) {
            ps.setString(1, title);
            ps.setString(2, artist);
            ps.setString(3, album);
            ps.setInt(4, duration);
            if (mood == null || mood.isBlank()) {
                ps.setNull(5, java.sql.Types.VARCHAR);
            } else {
                ps.setString(5, mood.trim());
            }
            ps.executeUpdate();
        }
    }

    public void deleteSong(int songId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM songs WHERE id=?")) {
            ps.setInt(1, songId);
            ps.executeUpdate();
        }
    }

    public void updateAudioPath(int songId, String audioPath) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE songs SET audio_path=? WHERE id=?")) {
            ps.setString(1, audioPath);
            ps.setInt(2, songId);
            ps.executeUpdate();
        }
    }

    public String getLyrics(int songId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT lyrics FROM songs WHERE id=?")) {
            ps.setInt(1, songId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        return null;
    }

    public void saveLyrics(int songId, String lyrics) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE songs SET lyrics=? WHERE id=?")) {
            ps.setString(1, lyrics);
            ps.setInt(2, songId);
            ps.executeUpdate();
        }
    }

    public void logPlayHistory(int songId) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO play_history(song_id) VALUES(?)")) {
            ps.setInt(1, songId);
            ps.executeUpdate();
        } catch (Exception ignored) {
        }
    }

    public String getRecentlyPlayedHistory() throws SQLException {
        StringBuilder sb = new StringBuilder();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT s.title, s.artist, h.played_at FROM play_history h JOIN songs s ON s.id=h.song_id ORDER BY h.id DESC LIMIT 20");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sb.append("♫ ").append(rs.getString(1)).append(" — ").append(rs.getString(2)).append("   [").append(rs.getTimestamp(3)).append("]\n");
            }
        }
        return sb.length() == 0 ? "No songs played yet." : sb.toString();
    }
}
