# MelodyDesk — Java Swing + MySQL JDBC (Modular Architecture)

MelodyDesk is a desktop music playlist and playback management application built with Java Swing and MySQL JDBC.

---

## Project Structure

The project has been organized into a clean, modular, and maintainable layered architecture:

```text
MusicPlaylistJDBC/
│
├── src/
│   └── main/
│       └── java/
│           ├── com/
│           │   ├── music/
│           │   │   └── MusicApp.java              # Compatibility entry point
│           │   │
│           │   └── musicplaylist/
│           │       ├── Main.java                  # Main application launcher
│           │       │
│           │       ├── database/
│           │       │   └── DBConnection.java      # JDBC connection & auto-schema migration
│           │       │
│           │       ├── model/
│           │       │   ├── Song.java              # Song record entity
│           │       │   └── Playlist.java          # Playlist record entity
│           │       │
│           │       ├── dao/
│           │       │   ├── SongDAO.java           # Song CRUD and query operations
│           │       │   └── PlaylistDAO.java       # Playlist CRUD and query operations
│           │       │
│           │       ├── service/
│           │       │   ├── MusicService.java      # Playlist and song management logic
│           │       │   └── AudioPlayerService.java # Pure Java MP3 & synthesized playback engine
│           │       │
│           │       ├── ui/
│           │       │   ├── MusicApp.java          # Main Swing application window
│           │       │   ├── ModernButton.java      # Custom anti-aliased rounded button
│           │       │   ├── PlayPauseButton.java   # Custom vector play/pause button
│           │       │   ├── NavButton.java         # Custom vector next/prev button
│           │       │   ├── ModeButton.java        # Custom shuffle/repeat mode toggle button
│           │       │   └── SpotifySliderUI.java   # Spotify-style seek & volume slider UI
│           │       │
│           │       └── util/
│           │           ├── AppTheme.java          # Dark Spotify color palette & styling constants
│           │           └── SQLTask.java           # Functional interface for safe SQL UI actions
│
├── database/
│   └── setup.sql                                  # MySQL database setup & song seed script
│
├── db.properties                                  # Optional local database credentials
├── pom.xml                                        # Maven configuration
└── README.md
```

---

## Requirements
- **JDK**: Java 17 or higher (tested with Java 26)
- **Build Tool**: Apache Maven 3.8+
- **Database**: MySQL Server 8+

---

## Setup & Running

### 1. Database Configuration
By default, the application connects to `jdbc:mysql://localhost:3306/music_playlist` with user `root`.
You can configure your password in either:
- The file `db.properties` in the project root:
  ```properties
  db.url=jdbc:mysql://localhost:3306/music_playlist
  db.user=root
  db.password=your_mysql_password
  ```
- Or via environment variables:
  ```powershell
  $env:MUSIC_DB_USER="root"
  $env:MUSIC_DB_PASSWORD="your_mysql_password"
  ```
- Or simply launch the application: if authentication is required, a secure login dialog will prompt you directly.

### 2. Build and Run via Maven
```powershell
mvn clean compile package -DskipTests
mvn exec:java
```

### 3. Run in VS Code
Open the **Run & Debug** panel (Ctrl+Shift+D) and choose either:
- **`Launch Main (Modular)`** (`com.musicplaylist.Main`)
- **`Launch MusicApp`** (`com.music.MusicApp`)
