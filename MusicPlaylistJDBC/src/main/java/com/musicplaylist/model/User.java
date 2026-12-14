package com.musicplaylist.model;

public record User(int id, String username, String displayName) {
    @Override
    public String toString() {
        return displayName != null && !displayName.isBlank() ? displayName : username;
    }
}
