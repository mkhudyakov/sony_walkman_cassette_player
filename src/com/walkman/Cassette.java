package com.walkman;

import java.io.File;
import java.util.*;

/**
 * A "logical cassette": a named tape holding an ordered list of song files
 * plus the index of the song the tape head is currently parked on.
 * Songs only ever play from the cassette that is loaded in the deck.
 */
public class Cassette {

    private String name;
    private final List<String> songPaths = new ArrayList<>();
    private int currentIndex = 0;

    public Cassette(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<String> getSongPaths() { return songPaths; }

    public int size() { return songPaths.size(); }
    public boolean isEmpty() { return songPaths.isEmpty(); }

    public int getCurrentIndex() { return currentIndex; }

    public void setCurrentIndex(int idx) {
        if (songPaths.isEmpty()) { currentIndex = 0; return; }
        this.currentIndex = Math.max(0, Math.min(idx, songPaths.size() - 1));
    }

    public void addSong(String path) {
        if (!songPaths.contains(path)) songPaths.add(path);
    }

    public void removeSong(int idx) {
        if (idx < 0 || idx >= songPaths.size()) return;
        songPaths.remove(idx);
        if (currentIndex >= songPaths.size()) currentIndex = Math.max(0, songPaths.size() - 1);
    }

    /** File for the currently selected song, or null if the tape is blank. */
    public File currentFile() {
        if (songPaths.isEmpty()) return null;
        return new File(songPaths.get(currentIndex));
    }

    public File fileAt(int idx) {
        if (idx < 0 || idx >= songPaths.size()) return null;
        return new File(songPaths.get(idx));
    }

    /** Display name for a song path (file name without extension). */
    public static String displayName(String path) {
        String n = new File(path).getName();
        int dot = n.lastIndexOf('.');
        if (dot > 0) n = n.substring(0, dot);
        return n.replace('_', ' ').trim();
    }

    public String currentDisplayName() {
        File f = currentFile();
        return f == null ? "" : displayName(f.getPath());
    }

    // -------------------------------------------------------- serialization

    public Map<String, Object> toJson() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("currentIndex", (double) currentIndex);
        m.put("songPaths", new ArrayList<Object>(songPaths));
        return m;
    }

    @SuppressWarnings("unchecked")
    public static Cassette fromJson(Map<String, Object> m) {
        Cassette c = new Cassette(String.valueOf(m.getOrDefault("name", "Untitled")));
        Object paths = m.get("songPaths");
        if (paths instanceof List) {
            for (Object o : (List<Object>) paths) c.songPaths.add(String.valueOf(o));
        }
        Object idx = m.get("currentIndex");
        if (idx instanceof Number) c.setCurrentIndex((int) ((Number) idx).doubleValue());
        return c;
    }
}
