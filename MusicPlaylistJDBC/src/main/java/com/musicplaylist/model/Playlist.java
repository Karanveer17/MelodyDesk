package com.musicplaylist.model;

public record Playlist(int id, String name) {
    @Override
    public String toString() {
        return name;
    }
}
