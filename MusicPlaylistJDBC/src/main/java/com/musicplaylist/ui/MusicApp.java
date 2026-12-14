package com.musicplaylist.ui;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.model.Playlist;
import com.musicplaylist.model.Song;
import com.musicplaylist.model.User;
import com.musicplaylist.service.AudioPlayerService;
import com.musicplaylist.service.LyricsService;
import com.musicplaylist.service.MusicService;
import com.musicplaylist.util.AppTheme;
import com.musicplaylist.util.SQLTask;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class MusicApp extends JFrame {

    private enum ViewMode {
        LIBRARY, PLAYLIST, LIKED, MOOD
    }

    private static final String[] MOOD_NAMES = {"Happy", "Sad", "Energetic", "Romantic", "Nostalgic"};

    // Services
    private final MusicService musicService = new MusicService();
    private final AudioPlayerService audioService = new AudioPlayerService();
    private final LyricsService lyricsService = new LyricsService(musicService);

    // Data models (using LinkedList)
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"#", "TITLE", "ARTIST", "ALBUM", "DURATION", "AUDIO"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JComboBox<Playlist> playlistBox = new JComboBox<>();
    private final JTextField search = new JTextField(18);
    private final List<Song> visible = new LinkedList<>();
    private final List<Song> queue = new LinkedList<>();
    private int current = -1;

    // View state
    private final User currentUser;
    private ViewMode viewMode = ViewMode.LIBRARY;
    private String activeMood = null;
    private final JLabel viewHeaderLabel = new JLabel("♫  ALL SONGS");
    private final JLabel viewCountBadge = new JLabel("0 tracks");
    private ModernButton likedSongsBtn;
    private final JPanel moodStripPanel = new JPanel(new BorderLayout(0, 8));
    private final List<MoodCardButton> moodCards = new ArrayList<>();
    private final AppleSpotifyUI.TrackCellRenderer trackRenderer = new AppleSpotifyUI.TrackCellRenderer();
    private AppleSpotifyUI.HeroBannerPanel heroBanner;
    private JLabel headerSubtitleLabel;
    private JLabel userBadge;
    private ModernButton themeToggleBtn;
    private JPanel topPanel;
    private JPanel sidebarPanel;
    private JPanel playerBarPanel;
    private JPanel bottomStatusPanel;
    private JScrollPane tableScroll;
    private final List<JPanel> mainBgPanels = new ArrayList<>();
    private final List<JPanel> sidebarBgPanels = new ArrayList<>();
    private final List<JPanel> playerBgPanels = new ArrayList<>();
    private final List<JLabel> primaryLabels = new ArrayList<>();
    private final List<JLabel> mutedLabels = new ArrayList<>();
    private final List<ModernButton> secondaryButtons = new ArrayList<>();

    // Playback state
    private boolean shuffle = false;
    private boolean repeat = false;
    private boolean showTimeRemaining = true;
    private int currentElapsedSeconds = 0;
    private Song activeSong = null;

    // Bottom Player Elements
    private final JLabel trackTitleLabel = new JLabel("No song playing");
    private final JLabel trackArtistLabel = new JLabel("Select a song to start listening");
    private final AppleSpotifyUI.AlbumArtPanel artworkBox = new AppleSpotifyUI.AlbumArtPanel();
    private final HeartButton likeBtn = new HeartButton();

    // Crisp Vector Playback Buttons
    private final PlayPauseButton playPauseBtn = new PlayPauseButton();
    private final NavButton prevBtn = new NavButton(false);
    private final NavButton nextBtn = new NavButton(true);
    private final ModeButton shuffleBtn = new ModeButton("⇄", "Shuffle Mode");
    private final ModeButton repeatBtn = new ModeButton("🔁", "Repeat Track");

    private final JLabel timeElapsedLabel = new JLabel("0:00");
    private final JLabel timeDurationLabel = new JLabel("0:00");
    private final JSlider progressSlider = new JSlider(0, 100, 0);
    private final JSlider volumeSlider = new JSlider(0, 100, 80);
    private final JLabel status = new JLabel("Ready");

    // Real-Time Progress Timer
    private final javax.swing.Timer progressTimer;
    private final Random random = new Random();

    // Modern Button Builders
    private ModernButton primaryButton(String text, final Runnable task) {
        ModernButton b = new ModernButton(text, AppTheme.SPOTIFY_GREEN, AppTheme.SPOTIFY_GREEN_HOVER, Color.BLACK, null, 8);
        b.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                task.run();
            }
        });
        return b;
    }

    private ModernButton secondaryButton(String text, final Runnable task) {
        ModernButton b = new ModernButton(text, AppTheme.CARD_BG, AppTheme.CARD_HOVER, AppTheme.TEXT_PRIMARY, AppTheme.CARD_BORDER, 8);
        b.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                task.run();
            }
        });
        secondaryButtons.add(b);
        return b;
    }

    private ModernButton dangerButton(String text, final Runnable task) {
        ModernButton b = new ModernButton(text, new Color(55, 20, 24), AppTheme.DANGER_RED, new Color(255, 175, 185), new Color(90, 30, 36), 8);
        b.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                task.run();
            }
        });
        return b;
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        status.setText("Error: " + ex.getMessage());
    }

    private void runSQL(SQLTask task) {
        try {
            task.run();
        } catch (Exception ex) {
            error(ex);
        }
    }

    // ==================== PLAYLIST & SONG DATA METHODS ====================

    private void loadPlaylists() throws SQLException {
        int previous = playlistBox.getSelectedItem() instanceof Playlist p ? p.id() : -1;
        playlistBox.removeAllItems();
        List<Playlist> playlists = musicService.getAllPlaylists(currentUser.id());
        for (Playlist pl : playlists) {
            playlistBox.addItem(pl);
        }
        for (int i = 0; i < playlistBox.getItemCount(); i++) {
            if (playlistBox.getItemAt(i).id() == previous) {
                playlistBox.setSelectedIndex(i);
                break;
            }
        }
    }

    private void clearMoodSelection() {
        for (MoodCardButton card : moodCards) {
            card.setSelectedMood(false);
        }
    }

    private void refreshSidebarAndMoodCounts() {
        try {
            int likedCount = musicService.getLikedCount();
            if (likedSongsBtn != null) {
                likedSongsBtn.setText("♥  Liked Songs (" + likedCount + ")");
            }
            Map<String, Integer> moodCounts = musicService.getMoodCounts();
            for (MoodCardButton card : moodCards) {
                int count = moodCounts.getOrDefault(card.getMoodName().toLowerCase(), 0);
                card.setSongCount(count);
            }
        } catch (SQLException ignored) {
        }
    }

    private void appendSongRow(int index, Song s) {
        String audioStatus = (s.audioPath() != null && !s.audioPath().isBlank()) ? "✔ Local MP3" : "♫ Tone/Preview";
        model.addRow(new Object[]{index, s.title(), s.artist(), s.album(), s.time(), audioStatus});
    }

    private void loadSongs() throws SQLException {
        visible.clear();
        model.setRowCount(0);
        Playlist activePlaylist = (Playlist) playlistBox.getSelectedItem();

        List<Song> loaded;
        String statusPrefix;
        switch (viewMode) {
            case PLAYLIST:
                if (activePlaylist == null) {
                    viewMode = ViewMode.LIBRARY;
                    loadSongs();
                    return;
                }
                viewHeaderLabel.setText("📂  PLAYLIST: " + activePlaylist.name().toUpperCase());
                loaded = musicService.getSongs(false, activePlaylist, search.getText());
                statusPrefix = "Playlist: " + activePlaylist.name();
                break;
            case LIKED:
                viewHeaderLabel.setText("♥  LIKED SONGS");
                loaded = musicService.getLikedSongs(search.getText());
                statusPrefix = "Liked Songs";
                break;
            case MOOD:
                if (activeMood == null || activeMood.isBlank()) {
                    viewMode = ViewMode.LIBRARY;
                    loadSongs();
                    return;
                }
                viewHeaderLabel.setText("🎭  MOOD: " + activeMood.toUpperCase());
                loaded = musicService.getSongsByMood(activeMood, search.getText());
                statusPrefix = "Mood: " + activeMood;
                break;
            default:
                viewHeaderLabel.setText("♫  ALL SONGS");
                loaded = musicService.getSongs(true, null, search.getText());
                statusPrefix = "Music Library";
                break;
        }

        int index = 1;
        int playingRow = -1;
        for (Song s : loaded) {
            visible.add(s);
            if (activeSong != null && s.id() == activeSong.id()) {
                playingRow = index - 1;
            }
            appendSongRow(index++, s);
        }
        trackRenderer.setPlayingModelRow(playingRow);

        String countText = visible.size() == 1 ? "1 song" : visible.size() + " songs";
        viewCountBadge.setText(countText);
        status.setText(statusPrefix + " • " + countText);
        if (headerSubtitleLabel != null) {
            headerSubtitleLabel.setText(statusPrefix + " • " + countText);
        }
        updateHeroBanner(activePlaylist, countText);
        refreshSidebarAndMoodCounts();
    }

    private void updateHeroBanner(Playlist activePlaylist, String countText) {
        if (heroBanner == null) return;
        switch (viewMode) {
            case LIKED:
                heroBanner.updateBanner(
                        "♥", "COLLECTION", "Liked Songs",
                        "Your favorite tracks • " + countText,
                        new Color(145, 22, 54), new Color(26, 18, 34)
                );
                break;
            case PLAYLIST:
                String plName = activePlaylist != null ? activePlaylist.name() : "Playlist";
                heroBanner.updateBanner(
                        "📂", "PLAYLIST", plName,
                        "Curated playlist • " + countText,
                        new Color(58, 38, 130), new Color(18, 18, 28)
                );
                break;
            case MOOD:
                String mName = activeMood != null ? activeMood : "Mood";
                Color mc = AppleSpotifyUI.moodColor(mName);
                Color grad1 = new Color(Math.max(25, mc.getRed() / 2), Math.max(25, mc.getGreen() / 2), Math.max(30, mc.getBlue() / 2));
                heroBanner.updateBanner(
                        "🎭", "MOOD MIX", mName + " Vibes",
                        "Songs matching your " + mName.toLowerCase() + " mood • " + countText,
                        grad1, new Color(18, 18, 26)
                );
                break;
            default:
                heroBanner.updateBanner(
                        "♫", "LIBRARY", "All Songs",
                        "Signed in as " + currentUser + " • " + countText,
                        new Color(20, 102, 54), new Color(16, 18, 24)
                );
                break;
        }
    }

    private Song selected() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        int m = table.convertRowIndexToModel(row);
        return m < visible.size() ? visible.get(m) : null;
    }

    private Song requireSelected() {
        Song s = selected();
        if (s == null) JOptionPane.showMessageDialog(this, "Please select a song from the list first.");
        return s;
    }

    private Playlist requirePlaylist() {
        Playlist p = (Playlist) playlistBox.getSelectedItem();
        if (p == null) JOptionPane.showMessageDialog(this, "No playlist available. Please create a playlist first (+ New Playlist).");
        return p;
    }

    // ==================== AUDIO PLAYBACK ENGINE ====================

    private void stopCurrentAudio() {
        audioService.stopCurrentAudio();
        playPauseBtn.setPlaying(false);
    }

    private void playSong(final Song song, final int startSecond) {
        if (song == null) return;
        stopCurrentAudio();

        activeSong = song;
        currentElapsedSeconds = Math.max(0, startSecond);

        if (!queue.contains(song)) {
            queue.clear();
            queue.addAll(visible);
        }
        current = queue.indexOf(song);

        trackTitleLabel.setText(song.title());
        trackArtistLabel.setText(song.artist() + " • " + song.album());
        artworkBox.updateForTrack(song.title(), song.mood());
        likeBtn.setLiked(song.favorite());
        int playingIdx = -1;
        for (int i = 0; i < visible.size(); i++) {
            if (visible.get(i).id() == song.id()) {
                playingIdx = i;
                break;
            }
        }
        trackRenderer.setPlayingModelRow(playingIdx);
        table.repaint();
        progressSlider.setMaximum(Math.max(1, song.seconds()));
        progressSlider.setValue(currentElapsedSeconds);
        updateDurationLabels();
        playPauseBtn.setPlaying(true);

        new Thread(new Runnable() {
            @Override
            public void run() {
                musicService.logPlayHistory(song.id());
            }
        }).start();

        progressTimer.restart();

        audioService.playSong(song, startSecond, new AudioPlayerService.PlaybackListener() {
            @Override
            public void onStatusUpdate(final String message) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        status.setText(message);
                    }
                });
            }

            @Override
            public void onPlaybackError(final String error) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        status.setText(error);
                    }
                });
            }
        });
    }

    private void togglePlayPause() {
        if (activeSong == null) {
            Song s = selected();
            if (s != null) {
                playSong(s, 0);
            } else if (!visible.isEmpty()) {
                playSong(visible.get(0), 0);
            }
            return;
        }

        if (audioService.isPlaying()) {
            audioService.setPlaying(false);
            audioService.setPaused(true);
            progressTimer.stop();
            playPauseBtn.setPlaying(false);
            status.setText("Paused: " + activeSong.title());
            audioService.closeMp3Player();
        } else if (audioService.isPaused()) {
            playSong(activeSong, currentElapsedSeconds);
            status.setText("Resumed: " + activeSong.title());
        } else {
            playSong(activeSong, 0);
        }
    }

    private void navigate(int direction) {
        if (queue.isEmpty()) {
            queue.clear();
            queue.addAll(visible);
            current = -1;
        }
        if (queue.isEmpty()) return;

        if (shuffle && direction > 0 && queue.size() > 1) {
            int next;
            do {
                next = random.nextInt(queue.size());
            } while (next == current);
            current = next;
        } else {
            current = (current + direction + queue.size()) % queue.size();
        }
        playSong(queue.get(current), 0);
    }

    private void updateDurationLabels() {
        if (activeSong == null) return;
        int total = activeSong.seconds();
        int elapsed = currentElapsedSeconds;

        timeElapsedLabel.setText("%d:%02d".formatted(elapsed / 60, elapsed % 60));

        if (showTimeRemaining) {
            int left = Math.max(0, total - elapsed);
            timeDurationLabel.setText("-%d:%02d".formatted(left / 60, left % 60));
        } else {
            timeDurationLabel.setText("%d:%02d".formatted(total / 60, total % 60));
        }
    }

    private void linkLocalAudioFile() {
        Song s = activeSong != null ? activeSong : requireSelected();
        if (s == null) return;

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select MP3 audio file for: " + s.title());
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Audio Files (*.mp3, *.wav)", "mp3", "wav"));
        int res = chooser.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                musicService.updateAudioPath(s.id(), file.getAbsolutePath());
                status.setText("Linked audio file to '" + s.title() + "'");
                loadSongs();
                if (activeSong != null && activeSong.id() == s.id()) {
                    Song updated = s.withAudioPath(file.getAbsolutePath());
                    playSong(updated, currentElapsedSeconds);
                }
            } catch (SQLException ex) {
                error(ex);
            }
        }
    }

    private void showLyricsDialog() {
        final Song target = activeSong != null ? activeSong : selected();
        if (target == null) {
            JOptionPane.showMessageDialog(this, "Please play or select a song first to view its lyrics.");
            return;
        }

        final JDialog dialog = new JDialog(this, "Lyrics — " + target.title(), false);
        dialog.setSize(520, 560);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(AppTheme.BG_MAIN);
        dialog.setLayout(new BorderLayout(0, 0));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.BG_SIDEBAR);
        header.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel titleLbl = new JLabel("🎤  " + target.title());
        titleLbl.setForeground(AppTheme.SPOTIFY_GREEN);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JLabel artistLbl = new JLabel(target.artist() + " • " + target.album());
        artistLbl.setForeground(AppTheme.TEXT_MUTED);
        artistLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setBackground(AppTheme.BG_SIDEBAR);
        titleStack.add(titleLbl);
        titleStack.add(Box.createVerticalStrut(3));
        titleStack.add(artistLbl);
        header.add(titleStack, BorderLayout.CENTER);
        dialog.add(header, BorderLayout.NORTH);

        final JTextArea lyricsArea = new JTextArea("Loading lyrics for \"" + target.title() + "\"...");
        lyricsArea.setBackground(AppTheme.BG_PLAYER);
        lyricsArea.setForeground(AppTheme.TEXT_PRIMARY);
        lyricsArea.setCaretColor(AppTheme.SPOTIFY_GREEN);
        lyricsArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lyricsArea.setLineWrap(true);
        lyricsArea.setWrapStyleWord(true);
        lyricsArea.setMargin(new Insets(14, 18, 14, 18));
        lyricsArea.setEditable(true);

        JScrollPane scrollPane = new JScrollPane(lyricsArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(AppTheme.BG_PLAYER);
        dialog.add(scrollPane, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(AppTheme.BG_SIDEBAR);
        footer.setBorder(new EmptyBorder(10, 18, 10, 18));

        final JLabel infoLbl = new JLabel("Fetching lyrics...");
        infoLbl.setForeground(AppTheme.TEXT_MUTED);
        infoLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footer.add(infoLbl, BorderLayout.WEST);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnGroup.setBackground(AppTheme.BG_SIDEBAR);

        ModernButton saveBtn = primaryButton("Save Lyrics", new Runnable() {
            @Override
            public void run() {
                String text = lyricsArea.getText().trim();
                try {
                    musicService.saveLyrics(target.id(), text);
                    infoLbl.setText("Saved to database");
                    status.setText("Saved lyrics for '" + target.title() + "'");
                } catch (SQLException ex) {
                    error(ex);
                }
            }
        });
        ModernButton closeBtn = secondaryButton("Close", new Runnable() {
            @Override
            public void run() {
                dialog.dispose();
            }
        });
        btnGroup.add(saveBtn);
        btnGroup.add(closeBtn);
        footer.add(btnGroup, BorderLayout.EAST);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String lyrics = lyricsService.loadOrFetchLyrics(target);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (lyrics != null && !lyrics.isBlank()) {
                                lyricsArea.setText(lyrics);
                                lyricsArea.setCaretPosition(0);
                                infoLbl.setText("Lyrics loaded (editable — click Save Lyrics to update)");
                            } else {
                                lyricsArea.setText("Lyrics not found automatically for \"" + target.title() + "\" by " + target.artist() + ".\n\nYou can paste or type the lyrics here and click 'Save Lyrics' to store them in the database.");
                                lyricsArea.setCaretPosition(0);
                                infoLbl.setText("Not found online — paste lyrics & Save");
                            }
                        }
                    });
                } catch (final Exception ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            lyricsArea.setText("Could not load lyrics: " + ex.getMessage());
                            infoLbl.setText("Error loading lyrics");
                        }
                    });
                }
            }
        }, "LyricsFetchThread").start();
    }

    // ==================== ALIGNED PLAYLIST ACTIONS ====================

    private void addToPlaylistAction() throws SQLException {
        Song s = requireSelected();
        if (s == null) return;

        List<Playlist> lists = musicService.getAllPlaylists(currentUser.id());

        if (lists.isEmpty()) {
            int createNow = JOptionPane.showConfirmDialog(this,
                    "No playlists exist yet. Would you like to create one now?",
                    "Create Playlist", JOptionPane.YES_NO_OPTION);
            if (createNow == JOptionPane.YES_OPTION) {
                newPlaylist();
            }
            return;
        }

        Playlist target;
        if (viewMode == ViewMode.PLAYLIST && playlistBox.getSelectedItem() instanceof Playlist cur) {
            target = cur;
        } else {
            Playlist[] array = lists.toArray(new Playlist[0]);
            target = (Playlist) JOptionPane.showInputDialog(this,
                    "Add '" + s.title() + "' to playlist:",
                    "Add to Playlist", JOptionPane.QUESTION_MESSAGE, null, array, array[0]);
        }

        if (target == null) return;

        int n = musicService.addSongToPlaylist(target.id(), s.id());
        if (n > 0) {
            status.setText("Added '" + s.title() + "' to " + target.name());
            JOptionPane.showMessageDialog(this, "Added '" + s.title() + "' to playlist '" + target.name() + "'.");
        } else {
            status.setText("'" + s.title() + "' is already in " + target.name());
            JOptionPane.showMessageDialog(this, "'" + s.title() + "' is already in playlist '" + target.name() + "'.");
        }
        if (viewMode == ViewMode.PLAYLIST) loadSongs();
    }

    private void removeFromPlaylistAction() throws SQLException {
        Song s = requireSelected();
        if (s == null) return;

        Playlist target;
        if (viewMode == ViewMode.PLAYLIST && playlistBox.getSelectedItem() instanceof Playlist cur) {
            target = cur;
        } else {
            List<Playlist> memberOf = musicService.getPlaylistsForSong(currentUser.id(), s.id());
            if (memberOf.isEmpty()) {
                JOptionPane.showMessageDialog(this, "'" + s.title() + "' is not in any playlist.");
                return;
            }
            Playlist[] array = memberOf.toArray(new Playlist[0]);
            target = (Playlist) JOptionPane.showInputDialog(this,
                    "Remove '" + s.title() + "' from playlist:",
                    "Remove from Playlist", JOptionPane.QUESTION_MESSAGE, null, array, array[0]);
        }

        if (target == null) return;

        int n = musicService.removeSongFromPlaylist(target.id(), s.id());
        if (n > 0) {
            status.setText("Removed '" + s.title() + "' from " + target.name());
            JOptionPane.showMessageDialog(this, "Removed '" + s.title() + "' from playlist '" + target.name() + "'.");
        }
        if (viewMode == ViewMode.PLAYLIST) loadSongs();
    }

    private void newPlaylist() throws SQLException {
        String name = JOptionPane.showInputDialog(this, "Enter Playlist Name:");
        if (name == null) return;
        name = name.trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Playlist name cannot be empty");

        int newId = musicService.createPlaylist(currentUser.id(), name);
        if (newId > 0) {
            loadPlaylists();
            for (int i = 0; i < playlistBox.getItemCount(); i++) {
                if (playlistBox.getItemAt(i).id() == newId) {
                    playlistBox.setSelectedIndex(i);
                    viewMode = ViewMode.PLAYLIST;
                    activeMood = null;
                    clearMoodSelection();
                    loadSongs();
                    break;
                }
            }
        }
        status.setText("Created playlist: " + name);
    }

    private void deletePlaylist() throws SQLException {
        Playlist p = requirePlaylist();
        if (p == null) return;

        int res = JOptionPane.showConfirmDialog(this,
                "Delete playlist '" + p.name() + "'?\n\n(Songs will remain in your Music Library)",
                "Confirm Delete Playlist", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (res != JOptionPane.YES_OPTION) return;

        musicService.deletePlaylist(currentUser.id(), p.id());
        status.setText("Deleted playlist: " + p.name());
        viewMode = ViewMode.LIBRARY;
        activeMood = null;
        clearMoodSelection();
        loadPlaylists();
        loadSongs();
    }

    private void recent() throws SQLException {
        String historyText = musicService.getRecentlyPlayedHistory();
        JTextArea area = new JTextArea(historyText, 16, 50);
        area.setBackground(AppTheme.BG_PLAYER);
        area.setForeground(AppTheme.TEXT_PRIMARY);
        area.setFont(new Font("Consolas", Font.PLAIN, 12));
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Recently Played History", JOptionPane.PLAIN_MESSAGE);
    }

    private void sort() {
        String[] choices = {"Title A-Z", "Artist A-Z", "Duration (Shortest)", "Duration (Longest)", "Album A-Z"};
        String choice = (String) JOptionPane.showInputDialog(this, "Sort songs by:", "Sort", JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
        if (choice == null) return;
        Comparator<Song> cmp;
        switch (choice) {
            case "Artist A-Z":
                cmp = new Comparator<Song>() {
                    @Override
                    public int compare(Song s1, Song s2) {
                        return s1.artist().compareToIgnoreCase(s2.artist());
                    }
                };
                break;
            case "Duration (Shortest)":
                cmp = new Comparator<Song>() {
                    @Override
                    public int compare(Song s1, Song s2) {
                        return Integer.compare(s1.seconds(), s2.seconds());
                    }
                };
                break;
            case "Duration (Longest)":
                cmp = new Comparator<Song>() {
                    @Override
                    public int compare(Song s1, Song s2) {
                        return Integer.compare(s2.seconds(), s1.seconds());
                    }
                };
                break;
            case "Album A-Z":
                cmp = new Comparator<Song>() {
                    @Override
                    public int compare(Song s1, Song s2) {
                        return s1.album().compareToIgnoreCase(s2.album());
                    }
                };
                break;
            default:
                cmp = new Comparator<Song>() {
                    @Override
                    public int compare(Song s1, Song s2) {
                        return s1.title().compareToIgnoreCase(s2.title());
                    }
                };
                break;
        }
        visible.sort(cmp);
        model.setRowCount(0);
        int idx = 1;
        for (Song s : visible) {
            appendSongRow(idx++, s);
        }
        status.setText("Sorted by " + choice);
    }

    private void addLibrarySong() throws SQLException {
        JTextField title = new JTextField(), artist = new JTextField(), album = new JTextField(), duration = new JTextField();

        // Clickable mood selector boxes (not a dropdown)
        ButtonGroup moodGroup = new ButtonGroup();
        JPanel moodBoxes = new JPanel(new GridLayout(2, 3, 6, 6));
        List<JToggleButton> moodButtons = new ArrayList<>();
        String[] options = {"None", "Happy", "Sad", "Energetic", "Romantic", "Nostalgic"};
        for (String opt : options) {
            JToggleButton tb = new JToggleButton(opt);
            tb.setFocusPainted(false);
            moodGroup.add(tb);
            moodBoxes.add(tb);
            moodButtons.add(tb);
            if (viewMode == ViewMode.MOOD && activeMood != null && activeMood.equalsIgnoreCase(opt)) {
                tb.setSelected(true);
            } else if ((viewMode != ViewMode.MOOD || activeMood == null) && "None".equals(opt)) {
                tb.setSelected(true);
            }
        }

        Object[] fields = {"Title:", title, "Artist:", artist, "Album:", album, "Duration in seconds:", duration, "Mood (optional):", moodBoxes};
        if (JOptionPane.showConfirmDialog(this, fields, "Add Song to Library", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        if (title.getText().isBlank() || artist.getText().isBlank() || album.getText().isBlank()) {
            throw new IllegalArgumentException("All fields are required");
        }
        int sec = Integer.parseInt(duration.getText().trim());
        if (sec <= 0) throw new IllegalArgumentException("Duration must be positive");

        String chosenMood = null;
        for (JToggleButton tb : moodButtons) {
            if (tb.isSelected() && !"None".equals(tb.getText())) {
                chosenMood = tb.getText();
                break;
            }
        }

        musicService.addLibrarySong(title.getText().trim(), artist.getText().trim(), album.getText().trim(), sec, chosenMood);
        if (chosenMood != null && viewMode == ViewMode.MOOD && chosenMood.equalsIgnoreCase(activeMood)) {
            // Stay in the selected mood view so the user sees the newly added song immediately
        } else if (chosenMood != null && viewMode == ViewMode.MOOD) {
            activeMood = chosenMood;
            for (MoodCardButton card : moodCards) {
                card.setSelectedMood(card.getMoodName().equalsIgnoreCase(chosenMood));
            }
        } else {
            viewMode = ViewMode.LIBRARY;
            activeMood = null;
            clearMoodSelection();
        }
        loadSongs();
    }

    private void setSongMoodAction() {
        final Song target = selected() != null ? selected() : activeSong;
        if (target == null) {
            JOptionPane.showMessageDialog(this, "Please select or play a song first to assign a mood.");
            return;
        }

        final JDialog dialog = new JDialog(this, "Set Mood — " + target.title(), true);
        dialog.setSize(520, 220);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(AppTheme.BG_MAIN);
        dialog.setLayout(new BorderLayout(0, 12));

        JLabel prompt = new JLabel("Choose a mood for \"" + target.title() + "\" by " + target.artist() + ":");
        prompt.setForeground(AppTheme.TEXT_PRIMARY);
        prompt.setFont(new Font("Segoe UI", Font.BOLD, 13));
        prompt.setBorder(new EmptyBorder(14, 16, 0, 16));
        dialog.add(prompt, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 5, 8, 0));
        grid.setBackground(AppTheme.BG_MAIN);
        grid.setBorder(new EmptyBorder(4, 16, 4, 16));

        String[] emojis = {"😊", "😢", "⚡", "💖", "🕰"};
        Color[] accents = {
                new Color(245, 190, 50),
                new Color(75, 145, 235),
                new Color(255, 120, 55),
                new Color(235, 75, 130),
                new Color(165, 115, 240)
        };

        for (int i = 0; i < MOOD_NAMES.length; i++) {
            final String moodName = MOOD_NAMES[i];
            MoodCardButton box = new MoodCardButton(emojis[i], moodName, accents[i]);
            box.setSelectedMood(target.mood() != null && target.mood().equalsIgnoreCase(moodName));
            box.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    runSQL(new SQLTask() {
                        @Override
                        public void run() throws Exception {
                            musicService.updateMood(target.id(), moodName);
                            if (activeSong != null && activeSong.id() == target.id()) {
                                activeSong = activeSong.withMood(moodName);
                            }
                            loadSongs();
                            status.setText("Set mood of '" + target.title() + "' to " + moodName);
                            dialog.dispose();
                        }
                    });
                }
            });
            grid.add(box);
        }
        dialog.add(grid, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        footer.setBackground(AppTheme.BG_SIDEBAR);
        footer.add(secondaryButton("Clear Mood", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        musicService.updateMood(target.id(), null);
                        if (activeSong != null && activeSong.id() == target.id()) {
                            activeSong = activeSong.withMood(null);
                        }
                        loadSongs();
                        status.setText("Cleared mood for '" + target.title() + "'");
                        dialog.dispose();
                    }
                });
            }
        }));
        footer.add(secondaryButton("Cancel", new Runnable() {
            @Override
            public void run() {
                dialog.dispose();
            }
        }));
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void toggleLikeAction() {
        final Song target = activeSong != null ? activeSong : selected();
        if (target == null) {
            JOptionPane.showMessageDialog(this, "Please play or select a song first to like it.");
            return;
        }
        final boolean newFav = !target.favorite();
        runSQL(new SQLTask() {
            @Override
            public void run() throws Exception {
                musicService.setFavorite(target.id(), newFav);
                likeBtn.setLiked(newFav);

                if (activeSong != null && activeSong.id() == target.id()) {
                    activeSong = activeSong.withFavorite(newFav);
                }
                for (int i = 0; i < visible.size(); i++) {
                    if (visible.get(i).id() == target.id()) {
                        visible.set(i, visible.get(i).withFavorite(newFav));
                    }
                }
                for (int i = 0; i < queue.size(); i++) {
                    if (queue.get(i).id() == target.id()) {
                        queue.set(i, queue.get(i).withFavorite(newFav));
                    }
                }

                if (viewMode == ViewMode.LIKED) {
                    loadSongs();
                } else {
                    refreshSidebarAndMoodCounts();
                }
                status.setText((newFav ? "Added to Liked Songs: " : "Removed from Liked Songs: ") + target.title());
            }
        });
    }

    private void deleteLibrarySong() throws SQLException {
        Song s = requireSelected();
        if (s == null) return;
        if (JOptionPane.showConfirmDialog(this, "Delete '" + s.title() + "' from library and all playlists?", "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        musicService.deleteLibrarySong(s.id());
        queue.clear();
        current = -1;
        loadSongs();
    }

    private void applyTheme() {
        getContentPane().setBackground(AppTheme.BG_MAIN);

        for (JPanel p : mainBgPanels) p.setBackground(AppTheme.BG_MAIN);
        for (JPanel p : sidebarBgPanels) p.setBackground(AppTheme.BG_SIDEBAR);
        for (JPanel p : playerBgPanels) p.setBackground(AppTheme.BG_PLAYER);
        for (JLabel l : primaryLabels) l.setForeground(AppTheme.TEXT_PRIMARY);
        for (JLabel l : mutedLabels) l.setForeground(AppTheme.TEXT_MUTED);
        for (ModernButton b : secondaryButtons) {
            b.updateColors(AppTheme.CARD_BG, AppTheme.CARD_HOVER, AppTheme.TEXT_PRIMARY, AppTheme.CARD_BORDER);
        }

        if (topPanel != null) {
            topPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER),
                    new EmptyBorder(12, 24, 12, 24)
            ));
        }
        if (playerBarPanel != null) {
            playerBarPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.CARD_BORDER),
                    new EmptyBorder(10, 24, 10, 24)
            ));
        }
        if (bottomStatusPanel != null) {
            bottomStatusPanel.setBackground(AppTheme.STATUS_BG);
        }
        status.setForeground(AppTheme.TEXT_MUTED);

        search.setBackground(AppTheme.CARD_BG);
        search.setForeground(AppTheme.TEXT_PRIMARY);
        search.setCaretColor(AppTheme.SPOTIFY_GREEN);
        search.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));

        playlistBox.setBackground(AppTheme.CARD_BG);
        playlistBox.setForeground(AppTheme.TEXT_PRIMARY);
        if (userBadge != null) {
            userBadge.setForeground(AppTheme.TEXT_PRIMARY);
            userBadge.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1),
                    new EmptyBorder(6, 12, 6, 12)
            ));
        }

        moodStripPanel.setBackground(AppTheme.BG_SIDEBAR);
        moodStripPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, AppTheme.CARD_BORDER),
                new EmptyBorder(14, 20, 16, 20)
        ));

        table.setBackground(AppTheme.BG_MAIN);
        table.setForeground(AppTheme.TEXT_PRIMARY);
        table.setGridColor(AppTheme.GRID_LINE);
        table.getTableHeader().setBackground(AppTheme.BG_MAIN);
        table.getTableHeader().setForeground(AppTheme.TEXT_MUTED);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER));
        if (tableScroll != null) {
            tableScroll.getViewport().setBackground(AppTheme.BG_MAIN);
        }

        if (themeToggleBtn != null) {
            themeToggleBtn.setText(AppTheme.isDarkMode() ? "☀  Light Mode" : "🌙  Dark Mode");
        }

        progressSlider.repaint();
        volumeSlider.repaint();
        revalidate();
        repaint();
    }

    private void logoutAction() {
        stopCurrentAudio();
        if (progressTimer != null) {
            progressTimer.stop();
        }
        dispose();
        SwingUtilities.invokeLater(() -> new AuthFrame().setVisible(true));
    }

    // ==================== MAIN APPLICATION WINDOW ====================

    public MusicApp() throws SQLException {
        this(new User(0, "guest", "Listener"));
    }

    public MusicApp(User currentUser) throws SQLException {
        super("MelodyDesk — Music Player & Playlist Manager");
        this.currentUser = currentUser != null ? currentUser : new User(0, "guest", "Listener");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new Dimension(1020, 640));
        setLocationRelativeTo(null);
        getContentPane().setBackground(AppTheme.BG_MAIN);
        setLayout(new BorderLayout(0, 0));

        DBConnection.ensureSchemaUpdates();

        // 1. TOP HEADER (Brand + Search + User Session & Logout)
        topPanel = new JPanel(new BorderLayout(16, 0));
        topPanel.setBackground(AppTheme.BG_SIDEBAR);
        sidebarBgPanels.add(topPanel);
        topPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER),
                new EmptyBorder(12, 24, 12, 24)
        ));

        JPanel brandStack = new JPanel();
        brandStack.setLayout(new BoxLayout(brandStack, BoxLayout.Y_AXIS));
        brandStack.setBackground(AppTheme.BG_SIDEBAR);
        sidebarBgPanels.add(brandStack);

        JLabel logo = new JLabel("♫  MELODYDESK");
        logo.setForeground(AppTheme.SPOTIFY_GREEN);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 21));
        headerSubtitleLabel = new JLabel("Music Library • 0 songs");
        headerSubtitleLabel.setForeground(AppTheme.TEXT_MUTED);
        headerSubtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        mutedLabels.add(headerSubtitleLabel);
        brandStack.add(logo);
        brandStack.add(Box.createVerticalStrut(2));
        brandStack.add(headerSubtitleLabel);
        topPanel.add(brandStack, BorderLayout.WEST);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        searchBar.setBackground(AppTheme.BG_SIDEBAR);
        sidebarBgPanels.add(searchBar);

        search.setBackground(AppTheme.CARD_BG);
        search.setForeground(AppTheme.TEXT_PRIMARY);
        search.setCaretColor(AppTheme.SPOTIFY_GREEN);
        search.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        search.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        search.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        loadSongs();
                    }
                });
            }
        });

        ModernButton searchBtn = secondaryButton("🔍", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        loadSongs();
                    }
                });
            }
        });
        searchBtn.setToolTipText("Search library");
        searchBar.add(search);
        searchBar.add(searchBtn);

        userBadge = new JLabel("👤 " + this.currentUser.displayName());
        userBadge.setForeground(AppTheme.TEXT_PRIMARY);
        userBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        searchBar.add(userBadge);

        ModernButton logoutBtn = new ModernButton(
                "Logout",
                new Color(52, 22, 32),
                AppTheme.APPLE_RED,
                Color.WHITE,
                new Color(105, 36, 54),
                14
        );
        logoutBtn.setToolTipText("Sign out and return to login screen");
        logoutBtn.addActionListener(e -> logoutAction());
        searchBar.add(logoutBtn);

        topPanel.add(searchBar, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // 2. SIDEBAR NAVIGATION
        sidebarPanel = new JPanel();
        sidebarPanel.setBackground(AppTheme.BG_SIDEBAR);
        sidebarBgPanels.add(sidebarPanel);
        sidebarPanel.setBorder(new EmptyBorder(16, 18, 18, 18));
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setPreferredSize(new Dimension(240, 0));

        // Top profile row in sidebar matching mockup
        JPanel profileRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        profileRow.setBackground(AppTheme.BG_SIDEBAR);
        profileRow.setMaximumSize(new Dimension(210, 32));
        profileRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebarBgPanels.add(profileRow);

        JLabel avatarDot = new JLabel("●");
        avatarDot.setForeground(AppTheme.SPOTIFY_GREEN);
        avatarDot.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel profileLbl = new JLabel("MelodyDesk • @" + this.currentUser.username());
        profileLbl.setForeground(AppTheme.TEXT_MUTED);
        profileLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        mutedLabels.add(profileLbl);
        profileRow.add(avatarDot);
        profileRow.add(profileLbl);
        sidebarPanel.add(profileRow);
        sidebarPanel.add(Box.createVerticalStrut(18));

        JLabel navTitle = new JLabel("LIBRARY");
        navTitle.setForeground(AppTheme.TEXT_MUTED);
        navTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        mutedLabels.add(navTitle);
        sidebarPanel.add(navTitle);
        sidebarPanel.add(Box.createVerticalStrut(10));

        ModernButton allSongsBtn = primaryButton("♫  All Songs", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        viewMode = ViewMode.LIBRARY;
                        activeMood = null;
                        clearMoodSelection();
                        loadSongs();
                    }
                });
            }
        });
        allSongsBtn.setMaximumSize(new Dimension(210, 38));
        sidebarPanel.add(allSongsBtn);
        sidebarPanel.add(Box.createVerticalStrut(10));

        likedSongsBtn = secondaryButton("♥  Liked Songs (0)", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        viewMode = ViewMode.LIKED;
                        activeMood = null;
                        clearMoodSelection();
                        loadSongs();
                    }
                });
            }
        });
        likedSongsBtn.setMaximumSize(new Dimension(210, 38));
        sidebarPanel.add(likedSongsBtn);
        sidebarPanel.add(Box.createVerticalStrut(22));

        JLabel playlistTitle = new JLabel("YOUR PLAYLISTS");
        playlistTitle.setForeground(AppTheme.TEXT_MUTED);
        playlistTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        mutedLabels.add(playlistTitle);
        sidebarPanel.add(playlistTitle);
        sidebarPanel.add(Box.createVerticalStrut(10));

        playlistBox.setMaximumSize(new Dimension(210, 36));
        playlistBox.setBackground(AppTheme.CARD_BG);
        playlistBox.setForeground(AppTheme.TEXT_PRIMARY);
        playlistBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        playlistBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBackground(isSelected ? AppTheme.CARD_HOVER : AppTheme.CARD_BG);
                setForeground(AppTheme.TEXT_PRIMARY);
                setBorder(new EmptyBorder(6, 10, 6, 10));
                return this;
            }
        });
        sidebarPanel.add(playlistBox);
        sidebarPanel.add(Box.createVerticalStrut(12));

        // Aligned Playlist Row 1: [ + New ] & [ 📂 Open ]
        JPanel playlistRow1 = new JPanel(new GridLayout(1, 2, 8, 0));
        playlistRow1.setBackground(AppTheme.BG_SIDEBAR);
        playlistRow1.setMaximumSize(new Dimension(210, 34));
        sidebarBgPanels.add(playlistRow1);

        ModernButton newPlaylistBtn = new ModernButton("+ New", new Color(34, 125, 220), new Color(54, 145, 240), Color.WHITE, null, 8);
        newPlaylistBtn.addActionListener(e -> runSQL(new SQLTask() {
            @Override
            public void run() throws Exception {
                newPlaylist();
            }
        }));
        ModernButton openPlaylistBtn = secondaryButton("📂 Open", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        if (playlistBox.getSelectedItem() != null) {
                            viewMode = ViewMode.PLAYLIST;
                            activeMood = null;
                            clearMoodSelection();
                            loadSongs();
                        } else {
                            JOptionPane.showMessageDialog(MusicApp.this, "No playlist selected. Create one first using '+ New'!");
                        }
                    }
                });
            }
        });
        playlistRow1.add(newPlaylistBtn);
        playlistRow1.add(openPlaylistBtn);
        sidebarPanel.add(playlistRow1);
        sidebarPanel.add(Box.createVerticalStrut(8));

        // Aligned Playlist Row 2: [ 🗑 Delete ] & [ ⏱ History ]
        JPanel playlistRow2 = new JPanel(new GridLayout(1, 2, 8, 0));
        playlistRow2.setBackground(AppTheme.BG_SIDEBAR);
        playlistRow2.setMaximumSize(new Dimension(210, 34));
        sidebarBgPanels.add(playlistRow2);

        ModernButton deletePlaylistBtn = dangerButton("🗑 Delete", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        deletePlaylist();
                    }
                });
            }
        });
        ModernButton recentBtn = secondaryButton("⏱ History", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        recent();
                    }
                });
            }
        });
        playlistRow2.add(deletePlaylistBtn);
        playlistRow2.add(recentBtn);
        sidebarPanel.add(playlistRow2);

        sidebarPanel.add(Box.createVerticalGlue());

        // Dark Mode / Light Mode Switch Button on the left sidebar
        themeToggleBtn = secondaryButton("☀  Light Mode", new Runnable() {
            @Override
            public void run() {
                AppTheme.setDarkMode(!AppTheme.isDarkMode());
                applyTheme();
            }
        });
        themeToggleBtn.setMaximumSize(new Dimension(210, 36));
        themeToggleBtn.setToolTipText("Switch between Dark Mode and Light Mode");
        sidebarPanel.add(themeToggleBtn);
        sidebarPanel.add(Box.createVerticalStrut(10));

        JLabel branding = new JLabel("MelodyDesk • @" + this.currentUser.username());
        branding.setForeground(AppTheme.TEXT_MUTED);
        branding.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        mutedLabels.add(branding);
        sidebarPanel.add(branding);
        add(sidebarPanel, BorderLayout.WEST);

        // 3. CENTER CONTENT (Action Bar Toolbar + Track Table)
        JPanel centerContainer = new JPanel(new BorderLayout(0, 0));
        centerContainer.setBackground(AppTheme.BG_MAIN);
        mainBgPanels.add(centerContainer);

        // --- ALIGNED ACTION BAR TOOLBAR (Above table) ---
        JPanel actionBar = new JPanel(new BorderLayout(16, 0));
        actionBar.setBackground(AppTheme.BG_MAIN);
        actionBar.setBorder(new EmptyBorder(10, 20, 10, 20));
        mainBgPanels.add(actionBar);

        // Left side: Header Title & Count Badge
        JPanel titleArea = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        titleArea.setBackground(AppTheme.BG_MAIN);
        mainBgPanels.add(titleArea);

        viewHeaderLabel.setForeground(AppTheme.TEXT_PRIMARY);
        viewHeaderLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
        primaryLabels.add(viewHeaderLabel);

        viewCountBadge.setForeground(AppTheme.SPOTIFY_GREEN);
        viewCountBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        viewCountBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(40, 110, 65), 1),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)
        ));

        titleArea.add(viewHeaderLabel);
        titleArea.add(viewCountBadge);
        actionBar.add(titleArea, BorderLayout.WEST);

        // Right side: 2-row 3x2 Aligned Buttons matching mockup
        JPanel actionsAligned = new JPanel(new GridLayout(2, 3, 6, 6));
        actionsAligned.setBackground(AppTheme.BG_MAIN);
        mainBgPanels.add(actionsAligned);

        ModernButton addToPlaylistBtn = primaryButton("+ To Playlist", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        addToPlaylistAction();
                    }
                });
            }
        });
        ModernButton removeFromPlaylistBtn = secondaryButton("− From Playlist", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        removeFromPlaylistAction();
                    }
                });
            }
        });
        ModernButton sortBtn = secondaryButton("↕ Sort", new Runnable() {
            @Override
            public void run() {
                sort();
            }
        });
        ModernButton addSongBtn = secondaryButton("+ Library Song", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        addLibrarySong();
                    }
                });
            }
        });
        ModernButton setMoodBtn = secondaryButton("🎭 Set Mood", new Runnable() {
            @Override
            public void run() {
                setSongMoodAction();
            }
        });
        ModernButton delSongBtn = dangerButton("🗑 Delete", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        deleteLibrarySong();
                    }
                });
            }
        });

        actionsAligned.add(addToPlaylistBtn);
        actionsAligned.add(removeFromPlaylistBtn);
        actionsAligned.add(sortBtn);
        actionsAligned.add(addSongBtn);
        actionsAligned.add(setMoodBtn);
        actionsAligned.add(delSongBtn);
        actionBar.add(actionsAligned, BorderLayout.EAST);

        // --- MOOD BOXES STRIP (Toggled by Mood button beside Lyrics — NOT a dropdown) ---
        moodStripPanel.setBackground(new Color(13, 13, 18));
        moodStripPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(46, 46, 60)),
                new EmptyBorder(14, 20, 16, 20)
        ));
        moodStripPanel.setVisible(false);

        JPanel moodHeader = new JPanel(new BorderLayout());
        moodHeader.setOpaque(false);

        JPanel moodTitleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        moodTitleGroup.setOpaque(false);
        JLabel moodStripTitle = new JLabel("✨  DISCOVER BY MOOD");
        moodStripTitle.setForeground(AppTheme.TEXT_PRIMARY);
        moodStripTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        primaryLabels.add(moodStripTitle);
        JLabel moodHint = new JLabel("Pick a mood box to filter songs • Add via '+ Library Song' or '🎭 Set Mood'");
        moodHint.setForeground(AppTheme.TEXT_MUTED);
        moodHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        mutedLabels.add(moodHint);
        moodTitleGroup.add(moodStripTitle);
        moodTitleGroup.add(moodHint);
        moodHeader.add(moodTitleGroup, BorderLayout.WEST);

        ModernButton closeMoodBtn = secondaryButton("✕ Close", new Runnable() {
            @Override
            public void run() {
                moodStripPanel.setVisible(false);
                moodStripPanel.revalidate();
                moodStripPanel.repaint();
            }
        });
        closeMoodBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        closeMoodBtn.setBorder(new EmptyBorder(4, 10, 4, 10));
        moodHeader.add(closeMoodBtn, BorderLayout.EAST);
        moodStripPanel.add(moodHeader, BorderLayout.NORTH);

        JPanel moodBoxesGrid = new JPanel(new GridLayout(1, 5, 14, 0));
        moodBoxesGrid.setOpaque(false);
        moodBoxesGrid.setBorder(new EmptyBorder(6, 0, 0, 0));

        String[] moodEmojis = {"😊", "😢", "⚡", "💖", "🕰"};
        String[] moodTaglines = {
                "Feel-good & upbeat",
                "Late night & mellow",
                "High energy & hype",
                "Warm & soulful",
                "Throwbacks & memories"
        };
        Color[] moodGradStart = {
                new Color(245, 158, 11),
                new Color(37, 99, 235),
                new Color(249, 115, 22),
                new Color(236, 72, 153),
                new Color(139, 92, 246)
        };
        Color[] moodGradEnd = {
                new Color(146, 64, 14),
                new Color(30, 27, 75),
                new Color(153, 27, 27),
                new Color(131, 24, 67),
                new Color(59, 7, 100)
        };
        for (int i = 0; i < MOOD_NAMES.length; i++) {
            final String moodName = MOOD_NAMES[i];
            final MoodCardButton card = new MoodCardButton(moodEmojis[i], moodName, moodTaglines[i], moodGradStart[i], moodGradEnd[i]);
            card.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    runSQL(new SQLTask() {
                        @Override
                        public void run() throws Exception {
                            clearMoodSelection();
                            card.setSelectedMood(true);
                            activeMood = moodName;
                            viewMode = ViewMode.MOOD;
                            loadSongs();
                        }
                    });
                }
            });
            moodCards.add(card);
            moodBoxesGrid.add(card);
        }
        moodStripPanel.add(moodBoxesGrid, BorderLayout.CENTER);

        heroBanner = new AppleSpotifyUI.HeroBannerPanel(new Runnable() {
            @Override
            public void run() {
                if (!visible.isEmpty()) {
                    queue.clear();
                    queue.addAll(visible);
                    playSong(visible.get(0), 0);
                }
            }
        });
        JPanel heroWrap = new JPanel(new BorderLayout());
        heroWrap.setBackground(AppTheme.BG_MAIN);
        heroWrap.setBorder(new EmptyBorder(14, 20, 2, 20));
        heroWrap.add(heroBanner, BorderLayout.CENTER);
        mainBgPanels.add(heroWrap);

        JPanel northStack = new JPanel();
        northStack.setLayout(new BoxLayout(northStack, BoxLayout.Y_AXIS));
        northStack.setBackground(AppTheme.BG_MAIN);
        northStack.add(heroWrap);
        northStack.add(actionBar);
        northStack.add(moodStripPanel);
        mainBgPanels.add(northStack);

        centerContainer.add(northStack, BorderLayout.NORTH);

        // --- TRACK TABLE ---
        table.setRowHeight(44);
        table.setBackground(AppTheme.BG_MAIN);
        table.setForeground(AppTheme.TEXT_PRIMARY);
        table.setSelectionBackground(new Color(42, 42, 54));
        table.setSelectionForeground(AppTheme.SPOTIFY_GREEN);
        table.setGridColor(new Color(26, 26, 34));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setBackground(AppTheme.BG_MAIN);
        table.getTableHeader().setForeground(AppTheme.TEXT_MUTED);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(42, 42, 52)));

        table.getColumnModel().getColumn(0).setMaxWidth(44);
        table.getColumnModel().getColumn(4).setMaxWidth(85);
        table.getColumnModel().getColumn(5).setMaxWidth(125);

        for (int c = 0; c < table.getColumnCount(); c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(trackRenderer);
        }

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        Song s = selected();
                        if (s != null) playSong(s, 0);
                    }
                }
            }
        });

        tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(AppTheme.BG_MAIN);
        tableScroll.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        tableScroll.getVerticalScrollBar().setUI(new AppleSpotifyUI.ModernScrollBarUI());
        tableScroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        centerContainer.add(tableScroll, BorderLayout.CENTER);

        add(centerContainer, BorderLayout.CENTER);

        // ==================== 4. BOTTOM PLAYER BAR ====================
        playerBarPanel = new JPanel(new BorderLayout(16, 0));
        playerBarPanel.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(playerBarPanel);
        playerBarPanel.setPreferredSize(new Dimension(0, 96));
        playerBarPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.CARD_BORDER),
                new EmptyBorder(10, 24, 10, 24)
        ));

        // --- LEFT SECTION: Now Playing Song Info, Artwork & Red Heart Like Button ---
        JPanel leftPanel = new JPanel(new BorderLayout(12, 0));
        leftPanel.setBackground(AppTheme.BG_PLAYER);
        leftPanel.setPreferredSize(new Dimension(300, 75));
        playerBgPanels.add(leftPanel);

        JPanel artworkWrap = new JPanel(new GridBagLayout());
        artworkWrap.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(artworkWrap);
        artworkWrap.add(artworkBox);
        leftPanel.add(artworkWrap, BorderLayout.WEST);

        JPanel trackInfo = new JPanel();
        trackInfo.setLayout(new BoxLayout(trackInfo, BoxLayout.Y_AXIS));
        trackInfo.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(trackInfo);

        trackTitleLabel.setForeground(AppTheme.TEXT_PRIMARY);
        trackTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        primaryLabels.add(trackTitleLabel);
        trackArtistLabel.setForeground(AppTheme.TEXT_MUTED);
        trackArtistLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        mutedLabels.add(trackArtistLabel);

        trackInfo.add(Box.createVerticalGlue());
        trackInfo.add(trackTitleLabel);
        trackInfo.add(Box.createVerticalStrut(4));
        trackInfo.add(trackArtistLabel);
        trackInfo.add(Box.createVerticalGlue());
        leftPanel.add(trackInfo, BorderLayout.CENTER);

        JPanel likeWrap = new JPanel(new GridBagLayout());
        likeWrap.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(likeWrap);
        likeBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleLikeAction();
            }
        });
        likeWrap.add(likeBtn);
        leftPanel.add(likeWrap, BorderLayout.EAST);
        playerBarPanel.add(leftPanel, BorderLayout.WEST);

        // --- CENTER SECTION: Playback Controls & Timeline ---
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(centerPanel);

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        controlsRow.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(controlsRow);

        shuffleBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                shuffle = !shuffle;
                shuffleBtn.setActive(shuffle);
                status.setText("Shuffle " + (shuffle ? "ON" : "OFF"));
            }
        });
        controlsRow.add(shuffleBtn);

        prevBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                navigate(-1);
            }
        });
        controlsRow.add(prevBtn);

        playPauseBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePlayPause();
            }
        });
        controlsRow.add(playPauseBtn);

        nextBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                navigate(1);
            }
        });
        controlsRow.add(nextBtn);

        repeatBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                repeat = !repeat;
                repeatBtn.setActive(repeat);
                status.setText("Repeat " + (repeat ? "ON" : "OFF"));
            }
        });
        controlsRow.add(repeatBtn);

        centerPanel.add(controlsRow);
        centerPanel.add(Box.createVerticalStrut(6));

        JPanel timelineRow = new JPanel(new BorderLayout(10, 0));
        timelineRow.setBackground(AppTheme.BG_PLAYER);
        timelineRow.setMaximumSize(new Dimension(560, 24));
        playerBgPanels.add(timelineRow);

        timeElapsedLabel.setForeground(AppTheme.TEXT_MUTED);
        timeElapsedLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        timeElapsedLabel.setPreferredSize(new Dimension(40, 20));
        timeElapsedLabel.setHorizontalAlignment(JLabel.RIGHT);
        mutedLabels.add(timeElapsedLabel);
        timelineRow.add(timeElapsedLabel, BorderLayout.WEST);

        progressSlider.setUI(new SpotifySliderUI(progressSlider, AppTheme.SLIDER_TRACK, AppTheme.SPOTIFY_GREEN));
        progressSlider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                if (progressSlider.getValueIsAdjusting()) {
                    currentElapsedSeconds = progressSlider.getValue();
                    updateDurationLabels();
                }
            }
        });
        progressSlider.addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent e) {
                if (activeSong != null) {
                    int targetSec = progressSlider.getValue();
                    playSong(activeSong, targetSec);
                }
            }
        });
        timelineRow.add(progressSlider, BorderLayout.CENTER);

        timeDurationLabel.setForeground(AppTheme.TEXT_MUTED);
        timeDurationLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        timeDurationLabel.setPreferredSize(new Dimension(46, 20));
        mutedLabels.add(timeDurationLabel);
        timeDurationLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        timeDurationLabel.setToolTipText("Click to toggle between remaining time and total duration");
        timeDurationLabel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                showTimeRemaining = !showTimeRemaining;
                updateDurationLabels();
            }
        });
        timelineRow.add(timeDurationLabel, BorderLayout.EAST);

        centerPanel.add(timelineRow);
        playerBarPanel.add(centerPanel, BorderLayout.CENTER);

        // --- RIGHT SECTION: Mood, Lyrics, Volume & Link Audio ---
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
        rightPanel.setBackground(AppTheme.BG_PLAYER);
        rightPanel.setPreferredSize(new Dimension(445, 75));
        playerBgPanels.add(rightPanel);

        ModernButton moodBtn = secondaryButton("🎭 Mood", new Runnable() {
            @Override
            public void run() {
                boolean show = !moodStripPanel.isVisible();
                moodStripPanel.setVisible(show);
                if (show) {
                    refreshSidebarAndMoodCounts();
                    status.setText("Mood boxes opened — select a mood to view matching songs");
                } else {
                    status.setText("Mood boxes hidden");
                }
                moodStripPanel.revalidate();
                moodStripPanel.repaint();
            }
        });
        moodBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        moodBtn.setToolTipText("Browse songs by mood (Happy, Sad, Energetic, Romantic, Nostalgic)");
        rightPanel.add(moodBtn);

        ModernButton lyricsBtn = secondaryButton("🎤 Lyrics", new Runnable() {
            @Override
            public void run() {
                showLyricsDialog();
            }
        });
        lyricsBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lyricsBtn.setToolTipText("View or edit lyrics for the playing song");
        rightPanel.add(lyricsBtn);

        ModernButton linkAudioBtn = secondaryButton("📁 Link MP3", new Runnable() {
            @Override
            public void run() {
                linkLocalAudioFile();
            }
        });
        linkAudioBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        linkAudioBtn.setToolTipText("Link any local .mp3 audio file to hear full audio");
        rightPanel.add(linkAudioBtn);

        final JLabel volIcon = new JLabel("🔊");
        volIcon.setForeground(AppTheme.TEXT_MUTED);
        volIcon.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        rightPanel.add(volIcon);

        volumeSlider.setPreferredSize(new Dimension(90, 18));
        volumeSlider.setUI(new SpotifySliderUI(volumeSlider, AppTheme.SLIDER_TRACK, AppTheme.TEXT_PRIMARY));
        volumeSlider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                int vol = volumeSlider.getValue();
                if (vol == 0) {
                    audioService.setCurrentGain(-80.0f);
                    volIcon.setText("🔇");
                } else {
                    audioService.setCurrentGain((float) (20.0 * Math.log10(vol / 100.0)));
                    volIcon.setText(vol > 50 ? "🔊" : "🔉");
                }
            }
        });
        rightPanel.add(volumeSlider);

        playerBarPanel.add(rightPanel, BorderLayout.EAST);

        // 5. STATUS BAR (Bottom line)
        JPanel statusContainer = new JPanel(new BorderLayout());
        statusContainer.setBackground(AppTheme.BG_PLAYER);
        playerBgPanels.add(statusContainer);
        statusContainer.add(playerBarPanel, BorderLayout.CENTER);

        bottomStatusPanel = new JPanel(new BorderLayout());
        bottomStatusPanel.setBackground(AppTheme.STATUS_BG);
        bottomStatusPanel.setBorder(new EmptyBorder(4, 20, 4, 20));
        status.setForeground(AppTheme.TEXT_MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        bottomStatusPanel.add(status, BorderLayout.WEST);

        statusContainer.add(bottomStatusPanel, BorderLayout.SOUTH);
        add(statusContainer, BorderLayout.SOUTH);

        // 6. REAL-TIME PROGRESS TIMER
        progressTimer = new javax.swing.Timer(250, new ActionListener() {
            private int subSecondCounter = 0;

            @Override
            public void actionPerformed(ActionEvent e) {
                if (audioService.isPlaying() && !audioService.isPaused() && activeSong != null) {
                    subSecondCounter++;
                    if (subSecondCounter >= 4) {
                        subSecondCounter = 0;
                        currentElapsedSeconds++;
                        if (!progressSlider.getValueIsAdjusting()) {
                            progressSlider.setValue(currentElapsedSeconds);
                        }
                        updateDurationLabels();

                        if (currentElapsedSeconds >= activeSong.seconds()) {
                            if (repeat) {
                                playSong(activeSong, 0);
                            } else {
                                navigate(1);
                            }
                        }
                    }
                }
            }
        });

        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting() && selected() != null) {
                    Song s = selected();
                    status.setText("Selected: " + s);
                    if (activeSong == null) {
                        likeBtn.setLiked(s.favorite());
                    }
                }
            }
        });

        audioService.setCurrentGain((float) (20.0 * Math.log10(volumeSlider.getValue() / 100.0)));

        loadPlaylists();
        loadSongs();
        queue.addAll(visible);
    }
}
