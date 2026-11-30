package com.musicplaylist.dao;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.model.Playlist;
import com.musicplaylist.model.Song;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

public class SongDAO {

    public List<Song> getSongs(boolean showingLibrary, Playlist activePlaylist, String searchText) throws SQLException {
        List<Song> songs = new LinkedList<>();
        String term = "%" + (searchText != null ? searchText.trim().toLowerCase(Locale.ROOT) : "") + "%";
        String sql;

        if (showingLibrary) {
            sql = "SELECT id, title, artist, album, duration, audio_path FROM songs " +
                  "WHERE LOWER(title) LIKE ? OR LOWER(artist) LIKE ? OR LOWER(album) LIKE ? ORDER BY id";
        } else {
            if (activePlaylist == null) {
                return songs;
            }
            sql = "SELECT s.id, s.title, s.artist, s.album, s.duration, s.audio_path FROM songs s " +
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
                    String audioPath = rs.getString(6);
                    Song s = new Song(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), audioPath);
                    songs.add(s);
                }
            }
        }
        return songs;
    }

    public void addSong(String title, String artist, String album, int duration) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO songs(title,artist,album,duration) VALUES(?,?,?,?)")) {
            ps.setString(1, title);
            ps.setString(2, artist);
            ps.setString(3, album);
            ps.setInt(4, duration);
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
