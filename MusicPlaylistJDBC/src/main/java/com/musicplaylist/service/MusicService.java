package com.musicplaylist.service;

import com.musicplaylist.dao.PlaylistDAO;
import com.musicplaylist.dao.SongDAO;
import com.musicplaylist.model.Playlist;
import com.musicplaylist.model.Song;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class MusicService {

    private final SongDAO songDAO;
    private final PlaylistDAO playlistDAO;

    public MusicService() {
        this.songDAO = new SongDAO();
        this.playlistDAO = new PlaylistDAO();
    }

    public MusicService(SongDAO songDAO, PlaylistDAO playlistDAO) {
        this.songDAO = songDAO;
        this.playlistDAO = playlistDAO;
    }

    public List<Song> getSongs(boolean showingLibrary, Playlist activePlaylist, String searchText) throws SQLException {
        return songDAO.getSongs(showingLibrary, activePlaylist, searchText);
    }

    public List<Song> getLikedSongs(String searchText) throws SQLException {
        return songDAO.getLikedSongs(searchText);
    }

    public List<Song> getSongsByMood(String mood, String searchText) throws SQLException {
        return songDAO.getSongsByMood(mood, searchText);
    }

    public Map<String, Integer> getMoodCounts() throws SQLException {
        return songDAO.getMoodCounts();
    }

    public int getLikedCount() throws SQLException {
        return songDAO.getLikedCount();
    }

    public void setFavorite(int songId, boolean favorite) throws SQLException {
        songDAO.setFavorite(songId, favorite);
    }

    public void updateMood(int songId, String mood) throws SQLException {
        songDAO.updateMood(songId, mood);
    }

    public void addLibrarySong(String title, String artist, String album, int duration) throws SQLException {
        songDAO.addSong(title, artist, album, duration);
    }

    public void addLibrarySong(String title, String artist, String album, int duration, String mood) throws SQLException {
        songDAO.addSong(title, artist, album, duration, mood);
    }

    public void deleteLibrarySong(int songId) throws SQLException {
        songDAO.deleteSong(songId);
    }

    public void updateAudioPath(int songId, String audioPath) throws SQLException {
        songDAO.updateAudioPath(songId, audioPath);
    }

    public String getLyrics(int songId) throws SQLException {
        return songDAO.getLyrics(songId);
    }

    public void saveLyrics(int songId, String lyrics) throws SQLException {
        songDAO.saveLyrics(songId, lyrics);
    }

    public void logPlayHistory(int songId) {
        songDAO.logPlayHistory(songId);
    }

    public String getRecentlyPlayedHistory() throws SQLException {
        return songDAO.getRecentlyPlayedHistory();
    }

    public List<Playlist> getAllPlaylists(int userId) throws SQLException {
        return playlistDAO.getAllPlaylists(userId);
    }

    public int createPlaylist(int userId, String name) throws SQLException {
        return playlistDAO.createPlaylist(userId, name);
    }

    public void deletePlaylist(int userId, int playlistId) throws SQLException {
        playlistDAO.deletePlaylist(userId, playlistId);
    }

    public int addSongToPlaylist(int playlistId, int songId) throws SQLException {
        return playlistDAO.addSongToPlaylist(playlistId, songId);
    }

    public int removeSongFromPlaylist(int playlistId, int songId) throws SQLException {
        return playlistDAO.removeSongFromPlaylist(playlistId, songId);
    }

    public List<Playlist> getPlaylistsForSong(int userId, int songId) throws SQLException {
        return playlistDAO.getPlaylistsForSong(userId, songId);
    }
}
