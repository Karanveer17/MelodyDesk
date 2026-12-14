package com.musicplaylist.service;

import com.musicplaylist.model.Song;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class LyricsService {

    private final MusicService musicService;
    private final HttpClient httpClient;

    public LyricsService(MusicService musicService) {
        this.musicService = musicService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String loadOrFetchLyrics(Song song) throws Exception {
        if (song == null) return null;

        String stored = musicService.getLyrics(song.id());
        if (stored != null && !stored.isBlank()) {
            return stored;
        }

        String fetched = fetchFromLrclibGet(song.artist(), song.title());
        if (isBlank(fetched)) {
            fetched = fetchFromLrclibSearch(song.artist(), song.title());
        }
        if (isBlank(fetched)) {
            fetched = fetchFromLyricsOvh(song.artist(), song.title());
        }

        if (!isBlank(fetched)) {
            musicService.saveLyrics(song.id(), fetched.trim());
            return fetched.trim();
        }
        return null;
    }

    private String fetchFromLrclibGet(String artist, String title) {
        try {
            String url = "https://lrclib.net/api/get?artist_name="
                    + encodeQuery(artist) + "&track_name=" + encodeQuery(title);
            String body = httpGet(url);
            if (body != null) {
                return extractJsonString(body, "plainLyrics");
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String fetchFromLrclibSearch(String artist, String title) {
        try {
            String url = "https://lrclib.net/api/search?q=" + encodeQuery(artist + " " + title);
            String body = httpGet(url);
            if (body != null) {
                return extractJsonString(body, "plainLyrics");
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String fetchFromLyricsOvh(String artist, String title) {
        try {
            String url = "https://api.lyrics.ovh/v1/"
                    + encodePath(artist) + "/" + encodePath(title);
            String body = httpGet(url);
            if (body != null) {
                return extractJsonString(body, "lyrics");
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String httpGet(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(6))
                .header("User-Agent", "MelodyDesk/1.0")
                .GET()
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() == 200) {
            return resp.body();
        }
        return null;
    }

    private static String encodeQuery(String value) {
        return URLEncoder.encode(value != null ? value : "", StandardCharsets.UTF_8);
    }

    private static String encodePath(String value) {
        return URLEncoder.encode(value != null ? value : "", StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    public static String extractJsonString(String json, String key) {
        if (json == null || key == null) return null;
        String pattern = "\"" + key + "\"";
        int searchFrom = 0;
        while (searchFrom < json.length()) {
            int keyIdx = json.indexOf(pattern, searchFrom);
            if (keyIdx < 0) return null;

            int colonIdx = json.indexOf(':', keyIdx + pattern.length());
            if (colonIdx < 0) return null;

            int i = colonIdx + 1;
            while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
                i++;
            }
            if (i >= json.length()) return null;

            if (json.charAt(i) == '"') {
                String parsed = readJsonStringLiteral(json, i + 1);
                if (!isBlank(parsed)) {
                    return parsed;
                }
            }
            searchFrom = colonIdx + 1;
        }
        return null;
    }

    private static String readJsonStringLiteral(String json, int startIdx) {
        StringBuilder sb = new StringBuilder();
        int i = startIdx;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                if (next == 'n') {
                    sb.append('\n');
                    i += 2;
                    continue;
                } else if (next == 'r') {
                    i += 2;
                    continue;
                } else if (next == 't') {
                    sb.append('\t');
                    i += 2;
                    continue;
                } else if (next == '"' || next == '\\' || next == '/') {
                    sb.append(next);
                    i += 2;
                    continue;
                } else if (next == 'u' && i + 5 < json.length()) {
                    String hex = json.substring(i + 2, i + 6);
                    try {
                        sb.append((char) Integer.parseInt(hex, 16));
                        i += 6;
                        continue;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }
}
