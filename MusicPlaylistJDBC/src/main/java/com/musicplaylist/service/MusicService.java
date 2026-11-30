package com.musicplaylist.service;

import com.musicplaylist.dao.PlaylistDAO;
import com.musicplaylist.dao.SongDAO;
import com.musicplaylist.model.Playlist;
import com.musicplaylist.model.Song;

import java.sql.SQLException;
import java.util.List;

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

    public void addLibrarySong(String title, String artist, String album, int duration) throws SQLException {
        songDAO.addSong(title, artist, album, duration);
    }

    public void deleteLibrarySong(int songId) throws SQLException {
        songDAO.deleteSong(songId);
    }

    public void updateAudioPath(int songId, String audioPath) throws SQLException {
        songDAO.updateAudioPath(songId, audioPath);
    }

    public void logPlayHistory(int songId) {
        songDAO.logPlayHistory(songId);
    }

    public String getRecentlyPlayedHistory() throws SQLException {
        return songDAO.getRecentlyPlayedHistory();
    }

    public List<Playlist> getAllPlaylists() throws SQLException {
        return playlistDAO.getAllPlaylists();
    }

    public int createPlaylist(String name) throws SQLException {
        return playlistDAO.createPlaylist(name);
    }

    public void deletePlaylist(int playlistId) throws SQLException {
        playlistDAO.deletePlaylist(playlistId);
    }

    public int addSongToPlaylist(int playlistId, int songId) throws SQLException {
        return playlistDAO.addSongToPlaylist(playlistId, songId);
    }

    public int removeSongFromPlaylist(int playlistId, int songId) throws SQLException {
        return playlistDAO.removeSongFromPlaylist(playlistId, songId);
    }

    public List<Playlist> getPlaylistsForSong(int songId) throws SQLException {
        return playlistDAO.getPlaylistsForSong(songId);
    }
}
