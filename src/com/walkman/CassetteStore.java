package com.walkman;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Persists the collection of cassettes to a local JSON file in the user's
 * home directory (~/.walkman/cassettes.json). Holds which cassette is the
 * one currently loaded in the deck.
 */
public class CassetteStore {

    private final Path file;
    private final List<Cassette> cassettes = new ArrayList<>();
    private String selectedName;

    public CassetteStore() {
        this(Paths.get(System.getProperty("user.home"), ".walkman", "cassettes.json"));
    }

    public CassetteStore(Path file) {
        this.file = file;
        load();
    }

    public List<Cassette> getCassettes() { return cassettes; }

    public Cassette getSelected() {
        for (Cassette c : cassettes) {
            if (c.getName().equals(selectedName)) return c;
        }
        return cassettes.isEmpty() ? null : cassettes.get(0);
    }

    public void setSelected(Cassette c) {
        if (c != null) selectedName = c.getName();
    }

    public Cassette createCassette(String name) {
        String unique = uniqueName(name);
        Cassette c = new Cassette(unique);
        cassettes.add(c);
        selectedName = unique;
        save();
        return c;
    }

    public void deleteCassette(Cassette c) {
        cassettes.remove(c);
        if (c.getName().equals(selectedName)) {
            selectedName = cassettes.isEmpty() ? null : cassettes.get(0).getName();
        }
        save();
    }

    private String uniqueName(String base) {
        String name = (base == null || base.isBlank()) ? "New Tape" : base.trim();
        Set<String> taken = new HashSet<>();
        for (Cassette c : cassettes) taken.add(c.getName());
        if (!taken.contains(name)) return name;
        for (int i = 2; ; i++) {
            String candidate = name + " " + i;
            if (!taken.contains(candidate)) return candidate;
        }
    }

    // ------------------------------------------------------------- I/O

    @SuppressWarnings("unchecked")
    public final void load() {
        cassettes.clear();
        selectedName = null;
        if (!Files.exists(file)) return;
        try {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (text.isBlank()) return;
            Object root = Json.parse(text);
            if (!(root instanceof Map)) return;
            Map<String, Object> m = (Map<String, Object>) root;
            Object sel = m.get("selected");
            if (sel != null) selectedName = String.valueOf(sel);
            Object list = m.get("cassettes");
            if (list instanceof List) {
                for (Object o : (List<Object>) list) {
                    if (o instanceof Map) cassettes.add(Cassette.fromJson((Map<String, Object>) o));
                }
            }
        } catch (Exception e) {
            System.err.println("Could not read cassettes.json: " + e.getMessage());
        }
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Map<String, Object> root = new LinkedHashMap<>();
            root.put("selected", selectedName);
            List<Object> arr = new ArrayList<>();
            for (Cassette c : cassettes) arr.add(c.toJson());
            root.put("cassettes", arr);
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, Json.write(root).getBytes(StandardCharsets.UTF_8));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Could not save cassettes.json: " + e.getMessage());
        }
    }

    public Path getFile() { return file; }
}
