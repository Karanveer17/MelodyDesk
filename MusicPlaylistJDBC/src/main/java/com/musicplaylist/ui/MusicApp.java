package com.musicplaylist.ui;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.model.Playlist;
import com.musicplaylist.model.Song;
import com.musicplaylist.service.AudioPlayerService;
import com.musicplaylist.service.MusicService;
import com.musicplaylist.util.AppTheme;
import com.musicplaylist.util.SQLTask;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

public class MusicApp extends JFrame {

    // Services
    private final MusicService musicService = new MusicService();
    private final AudioPlayerService audioService = new AudioPlayerService();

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
    private boolean showingLibrary = true;
    private final JLabel viewHeaderLabel = new JLabel("♫  ALL SONGS");
    private final JLabel viewCountBadge = new JLabel("0 tracks");

    // Playback state
    private boolean shuffle = false;
    private boolean repeat = false;
    private boolean showTimeRemaining = true;
    private int currentElapsedSeconds = 0;
    private Song activeSong = null;

    // Bottom Player Elements
    private final JLabel trackTitleLabel = new JLabel("No song playing");
    private final JLabel trackArtistLabel = new JLabel("Select a song to start listening");
    private final JPanel artworkBox = new JPanel();
    private final JButton likeBtn = new JButton("♡");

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
        List<Playlist> playlists = musicService.getAllPlaylists();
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

    private void loadSongs() throws SQLException {
        visible.clear();
        model.setRowCount(0);
        Playlist activePlaylist = (Playlist) playlistBox.getSelectedItem();

        if (showingLibrary) {
            viewHeaderLabel.setText("♫  ALL SONGS");
        } else {
            if (activePlaylist == null) {
                showingLibrary = true;
                loadSongs();
                return;
            }
            viewHeaderLabel.setText("📂  PLAYLIST: " + activePlaylist.name().toUpperCase());
        }

        List<Song> loaded = musicService.getSongs(showingLibrary, activePlaylist, search.getText());
        int index = 1;
        for (Song s : loaded) {
            visible.add(s);
            String audioStatus = (s.audioPath() != null && !s.audioPath().isBlank()) ? "✔ Local MP3" : "♫ Tone/Preview";
            model.addRow(new Object[]{index++, s.title(), s.artist(), s.album(), s.time(), audioStatus});
        }

        viewCountBadge.setText(visible.size() + " songs");
        status.setText((showingLibrary ? "Music Library" : "Playlist: " + (activePlaylist != null ? activePlaylist.name() : "")) + " • " + visible.size() + " songs");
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
            public void onStatusUpdate(String message) {
                status.setText(message);
            }

            @Override
            public void onPlaybackError(String error) {
                status.setText(error);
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
                    Song updated = new Song(s.id(), s.title(), s.artist(), s.album(), s.seconds(), file.getAbsolutePath());
                    playSong(updated, currentElapsedSeconds);
                }
            } catch (SQLException ex) {
                error(ex);
            }
        }
    }

    // ==================== ALIGNED PLAYLIST ACTIONS ====================

    private void addToPlaylistAction() throws SQLException {
        Song s = requireSelected();
        if (s == null) return;

        List<Playlist> lists = musicService.getAllPlaylists();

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
        if (!showingLibrary && playlistBox.getSelectedItem() instanceof Playlist cur) {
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
        if (!showingLibrary) loadSongs();
    }

    private void removeFromPlaylistAction() throws SQLException {
        Song s = requireSelected();
        if (s == null) return;

        Playlist target;
        if (!showingLibrary && playlistBox.getSelectedItem() instanceof Playlist cur) {
            target = cur;
        } else {
            List<Playlist> memberOf = musicService.getPlaylistsForSong(s.id());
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
        if (!showingLibrary) loadSongs();
    }

    private void newPlaylist() throws SQLException {
        String name = JOptionPane.showInputDialog(this, "Enter Playlist Name:");
        if (name == null) return;
        name = name.trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Playlist name cannot be empty");

        int newId = musicService.createPlaylist(name);
        if (newId > 0) {
            loadPlaylists();
            for (int i = 0; i < playlistBox.getItemCount(); i++) {
                if (playlistBox.getItemAt(i).id() == newId) {
                    playlistBox.setSelectedIndex(i);
                    showingLibrary = false;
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

        musicService.deletePlaylist(p.id());
        status.setText("Deleted playlist: " + p.name());
        showingLibrary = true;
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
            String audioStatus = (s.audioPath() != null && !s.audioPath().isBlank()) ? "✔ Local MP3" : "♫ Tone/Preview";
            model.addRow(new Object[]{idx++, s.title(), s.artist(), s.album(), s.time(), audioStatus});
        }
        status.setText("Sorted by " + choice);
    }

    private void addLibrarySong() throws SQLException {
        JTextField title = new JTextField(), artist = new JTextField(), album = new JTextField(), duration = new JTextField();
        Object[] fields = {"Title:", title, "Artist:", artist, "Album:", album, "Duration in seconds:", duration};
        if (JOptionPane.showConfirmDialog(this, fields, "Add Song to Library", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        if (title.getText().isBlank() || artist.getText().isBlank() || album.getText().isBlank()) {
            throw new IllegalArgumentException("All fields are required");
        }
        int sec = Integer.parseInt(duration.getText().trim());
        if (sec <= 0) throw new IllegalArgumentException("Duration must be positive");

        musicService.addLibrarySong(title.getText().trim(), artist.getText().trim(), album.getText().trim(), sec);
        showingLibrary = true;
        loadSongs();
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

    // ==================== MAIN APPLICATION WINDOW ====================

    public MusicApp() throws SQLException {
        super("MelodyDesk — Spotify Player & Playlist Manager");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1220, 740);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
        getContentPane().setBackground(AppTheme.BG_MAIN);
        setLayout(new BorderLayout(0, 0));

        DBConnection.ensureSchemaUpdates();

        // 1. TOP HEADER (Brand + Search)
        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setBackground(AppTheme.BG_SIDEBAR);
        top.setBorder(new EmptyBorder(16, 24, 16, 24));

        JLabel logo = new JLabel("♫  MELODYDESK");
        logo.setForeground(AppTheme.SPOTIFY_GREEN);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        top.add(logo, BorderLayout.WEST);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        searchBar.setBackground(AppTheme.BG_SIDEBAR);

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

        ModernButton searchBtn = secondaryButton("Search", new Runnable() {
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
        searchBar.add(new JLabel("Search Library: ") {{
            setForeground(AppTheme.TEXT_MUTED);
            setFont(new Font("Segoe UI", Font.PLAIN, 12));
        }});
        searchBar.add(search);
        searchBar.add(searchBtn);
        top.add(searchBar, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // 2. SIDEBAR NAVIGATION
        JPanel sidebar = new JPanel();
        sidebar.setBackground(AppTheme.BG_SIDEBAR);
        sidebar.setBorder(new EmptyBorder(22, 18, 22, 18));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(240, 0));

        JLabel navTitle = new JLabel("LIBRARY");
        navTitle.setForeground(AppTheme.TEXT_MUTED);
        navTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        sidebar.add(navTitle);
        sidebar.add(Box.createVerticalStrut(12));

        ModernButton allSongsBtn = primaryButton("♫  All Songs", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        showingLibrary = true;
                        loadSongs();
                    }
                });
            }
        });
        allSongsBtn.setMaximumSize(new Dimension(210, 38));
        sidebar.add(allSongsBtn);
        sidebar.add(Box.createVerticalStrut(24));

        JLabel playlistTitle = new JLabel("YOUR PLAYLISTS");
        playlistTitle.setForeground(AppTheme.TEXT_MUTED);
        playlistTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        sidebar.add(playlistTitle);
        sidebar.add(Box.createVerticalStrut(10));

        playlistBox.setMaximumSize(new Dimension(210, 36));
        playlistBox.setBackground(AppTheme.CARD_BG);
        playlistBox.setForeground(AppTheme.TEXT_PRIMARY);
        playlistBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sidebar.add(playlistBox);
        sidebar.add(Box.createVerticalStrut(12));

        // Aligned Playlist Row 1: [ Open ] & [ + New ]
        JPanel playlistRow1 = new JPanel(new GridLayout(1, 2, 8, 0));
        playlistRow1.setBackground(AppTheme.BG_SIDEBAR);
        playlistRow1.setMaximumSize(new Dimension(210, 34));

        ModernButton openPlaylistBtn = secondaryButton("📂 Open", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        if (playlistBox.getSelectedItem() != null) {
                            showingLibrary = false;
                            loadSongs();
                        } else {
                            JOptionPane.showMessageDialog(MusicApp.this, "No playlist selected. Create one first using '+ New'!");
                        }
                    }
                });
            }
        });
        ModernButton newPlaylistBtn = secondaryButton("+ New", new Runnable() {
            @Override
            public void run() {
                runSQL(new SQLTask() {
                    @Override
                    public void run() throws Exception {
                        newPlaylist();
                    }
                });
            }
        });
        playlistRow1.add(openPlaylistBtn);
        playlistRow1.add(newPlaylistBtn);
        sidebar.add(playlistRow1);
        sidebar.add(Box.createVerticalStrut(8));

        // Aligned Playlist Row 2: [ 🗑 Delete ] & [ ⏱ Recent ]
        JPanel playlistRow2 = new JPanel(new GridLayout(1, 2, 8, 0));
        playlistRow2.setBackground(AppTheme.BG_SIDEBAR);
        playlistRow2.setMaximumSize(new Dimension(210, 34));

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
        sidebar.add(playlistRow2);

        sidebar.add(Box.createVerticalGlue());

        JLabel branding = new JLabel("Spotify Bar • Java 26");
        branding.setForeground(new Color(90, 90, 90));
        branding.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sidebar.add(branding);
        add(sidebar, BorderLayout.WEST);

        // 3. CENTER CONTENT (Action Bar Toolbar + Track Table)
        JPanel centerContainer = new JPanel(new BorderLayout(0, 0));
        centerContainer.setBackground(AppTheme.BG_MAIN);

        // --- ALIGNED ACTION BAR TOOLBAR (Above table) ---
        JPanel actionBar = new JPanel(new BorderLayout(16, 0));
        actionBar.setBackground(AppTheme.BG_MAIN);
        actionBar.setBorder(new EmptyBorder(14, 20, 10, 20));

        // Left side: Header Title & Count Badge
        JPanel titleArea = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        titleArea.setBackground(AppTheme.BG_MAIN);

        viewHeaderLabel.setForeground(AppTheme.TEXT_PRIMARY);
        viewHeaderLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));

        viewCountBadge.setForeground(AppTheme.SPOTIFY_GREEN);
        viewCountBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        viewCountBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(40, 70, 50), 1),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)
        ));

        titleArea.add(viewHeaderLabel);
        titleArea.add(viewCountBadge);
        actionBar.add(titleArea, BorderLayout.WEST);

        // Right side: Aligned Buttons (+ Add to Playlist, − Remove from Playlist, Sort, Add Song, Delete Song)
        JPanel actionsAligned = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsAligned.setBackground(AppTheme.BG_MAIN);

        ModernButton addToPlaylistBtn = primaryButton("+ Add to Playlist", new Runnable() {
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
        ModernButton removeFromPlaylistBtn = secondaryButton("− Remove from Playlist", new Runnable() {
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
        ModernButton delSongBtn = dangerButton("🗑 Delete Song", new Runnable() {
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
        actionsAligned.add(delSongBtn);
        actionBar.add(actionsAligned, BorderLayout.EAST);

        centerContainer.add(actionBar, BorderLayout.NORTH);

        // --- TRACK TABLE ---
        table.setRowHeight(40);
        table.setBackground(AppTheme.BG_MAIN);
        table.setForeground(AppTheme.TEXT_PRIMARY);
        table.setSelectionBackground(new Color(42, 42, 42));
        table.setSelectionForeground(AppTheme.SPOTIFY_GREEN);
        table.setGridColor(new Color(28, 28, 28));
        table.setShowVerticalLines(false);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setBackground(AppTheme.BG_MAIN);
        table.getTableHeader().setForeground(AppTheme.TEXT_MUTED);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(45, 45, 45)));

        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.getColumnModel().getColumn(4).setMaxWidth(80);
        table.getColumnModel().getColumn(5).setMaxWidth(130);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        table.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Song s = selected();
                    if (s != null) playSong(s, 0);
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(AppTheme.BG_MAIN);
        scroll.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        centerContainer.add(scroll, BorderLayout.CENTER);

        add(centerContainer, BorderLayout.CENTER);

        // ==================== 4. SPOTIFY BOTTOM PLAYER BAR ====================
        JPanel playerBar = new JPanel(new BorderLayout(16, 0));
        playerBar.setBackground(AppTheme.BG_PLAYER);
        playerBar.setPreferredSize(new Dimension(0, 96));
        playerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(40, 40, 40)),
                new EmptyBorder(10, 24, 10, 24)
        ));

        // --- LEFT SECTION: Now Playing Song Info & Artwork ---
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        leftPanel.setBackground(AppTheme.BG_PLAYER);
        leftPanel.setPreferredSize(new Dimension(300, 75));

        artworkBox.setPreferredSize(new Dimension(56, 56));
        artworkBox.setBackground(AppTheme.CARD_BG);
        artworkBox.setBorder(BorderFactory.createLineBorder(new Color(50, 50, 50), 1));
        artworkBox.setLayout(new GridBagLayout());
        JLabel artIcon = new JLabel("♫");
        artIcon.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        artIcon.setForeground(AppTheme.SPOTIFY_GREEN);
        artworkBox.add(artIcon);
        leftPanel.add(artworkBox);

        JPanel trackInfo = new JPanel();
        trackInfo.setLayout(new BoxLayout(trackInfo, BoxLayout.Y_AXIS));
        trackInfo.setBackground(AppTheme.BG_PLAYER);
        trackInfo.setPreferredSize(new Dimension(190, 52));

        trackTitleLabel.setForeground(AppTheme.TEXT_PRIMARY);
        trackTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        trackArtistLabel.setForeground(AppTheme.TEXT_MUTED);
        trackArtistLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        trackInfo.add(Box.createVerticalStrut(4));
        trackInfo.add(trackTitleLabel);
        trackInfo.add(Box.createVerticalStrut(4));
        trackInfo.add(trackArtistLabel);
        leftPanel.add(trackInfo);

        likeBtn.setBackground(AppTheme.BG_PLAYER);
        likeBtn.setForeground(AppTheme.TEXT_MUTED);
        likeBtn.setFont(new Font("Segoe UI", Font.BOLD, 18));
        likeBtn.setBorder(BorderFactory.createEmptyBorder());
        likeBtn.setFocusPainted(false);
        likeBtn.setContentAreaFilled(false);
        likeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        likeBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (activeSong != null) {
                    boolean fav = likeBtn.getText().equals("♥");
                    likeBtn.setText(fav ? "♡" : "♥");
                    likeBtn.setForeground(fav ? AppTheme.TEXT_MUTED : AppTheme.SPOTIFY_GREEN);
                    status.setText((fav ? "Removed from" : "Added to") + " Favorites: " + activeSong.title());
                }
            }
        });
        leftPanel.add(likeBtn);
        playerBar.add(leftPanel, BorderLayout.WEST);

        // --- CENTER SECTION: Playback Controls & Spotify Timeline ---
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBackground(AppTheme.BG_PLAYER);

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        controlsRow.setBackground(AppTheme.BG_PLAYER);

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

        timeElapsedLabel.setForeground(AppTheme.TEXT_MUTED);
        timeElapsedLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        timeElapsedLabel.setPreferredSize(new Dimension(40, 20));
        timeElapsedLabel.setHorizontalAlignment(JLabel.RIGHT);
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
        playerBar.add(centerPanel, BorderLayout.CENTER);

        // --- RIGHT SECTION: Volume & Link Audio ---
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 16));
        rightPanel.setBackground(AppTheme.BG_PLAYER);
        rightPanel.setPreferredSize(new Dimension(280, 75));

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

        playerBar.add(rightPanel, BorderLayout.EAST);

        // 5. STATUS BAR (Bottom line)
        JPanel statusContainer = new JPanel(new BorderLayout());
        statusContainer.setBackground(AppTheme.BG_PLAYER);
        statusContainer.add(playerBar, BorderLayout.CENTER);

        JPanel bottomStatus = new JPanel(new BorderLayout());
        bottomStatus.setBackground(new Color(14, 14, 14));
        bottomStatus.setBorder(new EmptyBorder(4, 20, 4, 20));
        status.setForeground(new Color(130, 130, 130));
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        bottomStatus.add(status, BorderLayout.WEST);

        statusContainer.add(bottomStatus, BorderLayout.SOUTH);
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
                    status.setText("Selected: " + selected());
                }
            }
        });

        loadPlaylists();
        loadSongs();
        queue.addAll(visible);
    }
}
