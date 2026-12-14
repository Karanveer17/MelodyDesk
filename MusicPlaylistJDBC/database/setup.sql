CREATE DATABASE IF NOT EXISTS music_playlist CHARACTER SET utf8mb4;
USE music_playlist;
CREATE TABLE IF NOT EXISTS songs (
  id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(160) NOT NULL,
  artist VARCHAR(160) NOT NULL,
  album VARCHAR(160) NOT NULL,
  duration INT NOT NULL,
  audio_path VARCHAR(500) NULL,
  is_favorite TINYINT NOT NULL DEFAULT 0,
  mood VARCHAR(50) NULL,
  lyrics TEXT NULL
);
CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(60) NOT NULL UNIQUE,
  display_name VARCHAR(100) NOT NULL,
  password_hash VARCHAR(128) NOT NULL,
  salt VARCHAR(64) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS playlists (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NULL,
  name VARCHAR(100) NOT NULL,
  UNIQUE KEY uq_playlists_user_name (user_id, name),
  FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS playlist_songs (playlist_id INT NOT NULL,song_id INT NOT NULL,position INT NOT NULL DEFAULT 0,PRIMARY KEY(playlist_id,song_id),FOREIGN KEY(playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,FOREIGN KEY(song_id) REFERENCES songs(id) ON DELETE CASCADE);
CREATE TABLE IF NOT EXISTS play_history (id BIGINT AUTO_INCREMENT PRIMARY KEY,song_id INT NOT NULL,played_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,FOREIGN KEY(song_id) REFERENCES songs(id) ON DELETE CASCADE);

-- Clean pre-made playlists if any
DELETE FROM playlist_songs WHERE playlist_id IN (1, 2, 3);
DELETE FROM playlists WHERE id IN (1, 2, 3);

-- Remove English, extra, and first 4 seeded songs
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
);

INSERT INTO songs(title,artist,album,duration,mood) SELECT seed.title,seed.artist,seed.album,seed.duration,seed.mood FROM (
 SELECT 'Heeriye' title,'Jasleen Royal' artist,'Heeriye' album,194 duration,'Romantic' mood UNION ALL
 SELECT 'Excuses','AP Dhillon','Hidden Gems',176,'Sad' UNION ALL
 SELECT 'Brown Munde','AP Dhillon','Brown Munde',255,'Energetic' UNION ALL
 SELECT 'Lover','Diljit Dosanjh','MoonChild Era',190,'Romantic' UNION ALL
 SELECT 'Hass Hass','Diljit Dosanjh','Hass Hass',160,'Happy' UNION ALL
 SELECT 'GOAT','Diljit Dosanjh','G.O.A.T.',223,'Energetic' UNION ALL
 SELECT 'Lemonade','Diljit Dosanjh','Drive Thru',174,'Happy' UNION ALL
 SELECT 'Softly','Karan Aujla','Making Memories',155,'Romantic' UNION ALL
 SELECT 'Winning Speech','Karan Aujla','Four Me',213,'Energetic' UNION ALL
 SELECT 'Raataan Lambiyan','Jubin Nautiyal','Shershaah',230,'Romantic' UNION ALL
 SELECT 'Pehle Bhi Main','Vishal Mishra','Animal',250,'Romantic' UNION ALL
 SELECT 'Ghost','Cheema Y','Area 51',148,'Energetic' UNION ALL
 SELECT 'Brownie','Cheema Y','Area 51',120,'Energetic' UNION ALL
 SELECT 'Not Sure','Cheema Y','Not Sure',156,'Energetic' UNION ALL
 SELECT 'Cheema Y Intro','Cheema Y','ANYWAY',158,'Energetic' UNION ALL
 SELECT 'LOA','Cheema Y','Area 51',154,'Energetic' UNION ALL
 SELECT 'Ashke','Karan Aujla','AUJLA SZN 1',218,'Happy' UNION ALL
 SELECT 'Rap Killa','Karan Aujla','AUJLA SZN 1',246,'Energetic' UNION ALL
 SELECT 'I''ma Do My Thing','Karan Aujla','P-POP CULTURE',193,'Energetic' UNION ALL
 SELECT 'Never Left','Shubh','Never Left',205,'Energetic'
) seed WHERE NOT EXISTS(SELECT 1 FROM songs s WHERE s.title=seed.title AND s.artist=seed.artist);

INSERT INTO songs(title,artist,album,duration,mood) SELECT seed.title,seed.artist,seed.album,seed.duration,seed.mood FROM (
 SELECT 'Apa Fer Milange' title,'Savi Kahlon' artist,'Apa Fer Milaange' album,255 duration,'Sad' mood UNION ALL
 SELECT 'Alfaaz','Alfaaz','Alfaaz',209,'Nostalgic' UNION ALL
 SELECT 'Haule Haule','Sukhwinder Singh','Rab Ne Bana Di Jodi',263,'Happy' UNION ALL
 SELECT 'Jeene Laga Hoon','Atif Aslam & Shreya Ghoshal','Ramaiya Vastavaiya',236,'Happy' UNION ALL
 SELECT 'Ranjha','B Praak & Jasleen Royal','Shershaah',288,'Sad' UNION ALL
 SELECT 'Saiyaara','Faheem Abdullah & Arslan Nizami','Saiyaara',370,'Sad' UNION ALL
 SELECT 'Kangna','Dr Zeus','Unda Da Influence',210,'Nostalgic' UNION ALL
 SELECT 'Chahun Main Ya Naa','Arijit Singh & Palak Muchhal','Aashiqui 2',304,'Romantic' UNION ALL
 SELECT 'Acchi Lagti Ho','Udit Narayan & Kavita Krishnamurthy','Kuch Naa Kaho',378,'Nostalgic' UNION ALL
 SELECT 'Tera Yaar Hoon Main','Arijit Singh','Sonu Ke Titu Ki Sweety',264,'Sad' UNION ALL
 SELECT 'Ye Vaada Raha','Kishore Kumar & Asha Bhosle','Yeh Vaada Raha',285,'Nostalgic' UNION ALL
 SELECT 'Dil To Pagal Hai','Lata Mangeshkar & Udit Narayan','Dil To Pagal Hai',330,'Nostalgic' UNION ALL
 SELECT 'Chura Liya Hai Tumne Jo Dil Ko','Asha Bhosle & Mohammed Rafi','Yaadon Ki Baaraat',330,'Nostalgic' UNION ALL
 SELECT 'Tum Se Hi','Mohit Chauhan','Jab We Met',321,'Romantic'
) seed WHERE NOT EXISTS(SELECT 1 FROM songs s WHERE s.title=seed.title AND s.artist=seed.artist);
