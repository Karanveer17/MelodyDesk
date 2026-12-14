package com.musicplaylist.model;

public record Song(int id, String title, String artist, String album, int seconds, String audioPath, boolean favorite, String mood) {
    public Song(int id, String title, String artist, String album, int seconds, String audioPath) {
        this(id, title, artist, album, seconds, audioPath, false, null);
    }

    public Song withFavorite(boolean fav) {
        return new Song(id, title, artist, album, seconds, audioPath, fav, mood);
    }

    public Song withMood(String newMood) {
        return new Song(id, title, artist, album, seconds, audioPath, favorite, newMood);
    }

    public Song withAudioPath(String newAudioPath) {
        return new Song(id, title, artist, album, seconds, newAudioPath, favorite, mood);
    }

    public String time() {
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }

    @Override
    public String toString() {
        return title + " — " + artist;
    }
}
