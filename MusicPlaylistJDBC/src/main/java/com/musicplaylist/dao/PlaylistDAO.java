package com.musicplaylist.dao;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.model.Playlist;

import java.sql.*;
import java.util.LinkedList;
import java.util.List;

public class PlaylistDAO {

    public List<Playlist> getAllPlaylists(int userId) throws SQLException {
        List<Playlist> list = new LinkedList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id, name FROM playlists WHERE user_id=? ORDER BY name")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Playlist(rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return list;
    }

    public int createPlaylist(int userId, String name) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO playlists(user_id, name) VALUES(?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, name);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return -1;
    }

    public void deletePlaylist(int userId, int playlistId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM playlists WHERE id=? AND user_id=?")) {
            ps.setInt(1, playlistId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public int addSongToPlaylist(int playlistId, int songId) throws SQLException {
        String sql = "INSERT IGNORE INTO playlist_songs(playlist_id, song_id, position) " +
                     "VALUES(?, ?, (SELECT COALESCE(MAX(x.pos), 0) + 1 FROM (SELECT position pos FROM playlist_songs WHERE playlist_id=?) x))";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, playlistId);
            ps.setInt(2, songId);
            ps.setInt(3, playlistId);
            return ps.executeUpdate();
        }
    }

    public int removeSongFromPlaylist(int playlistId, int songId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM playlist_songs WHERE playlist_id=? AND song_id=?")) {
            ps.setInt(1, playlistId);
            ps.setInt(2, songId);
            return ps.executeUpdate();
        }
    }

    public List<Playlist> getPlaylistsForSong(int userId, int songId) throws SQLException {
        List<Playlist> memberOf = new LinkedList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT p.id, p.name FROM playlists p JOIN playlist_songs ps ON p.id=ps.playlist_id WHERE ps.song_id=? AND p.user_id=? ORDER BY p.name")) {
            ps.setInt(1, songId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    memberOf.add(new Playlist(rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return memberOf;
    }
}
