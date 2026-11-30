package com.musicplaylist.model;

public record Song(int id, String title, String artist, String album, int seconds, String audioPath) {
    public String time() {
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }

    @Override
    public String toString() {
        return title + " — " + artist;
    }
}
