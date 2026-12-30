package dev.velo.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Flat key/value config. Bad or missing values fall back to defaults; it never throws to the game. */
public final class Config {
    private final Path file;
    private final Properties p = new Properties();
    private boolean dirty;

    public Config(Path file) { this.file = file; load(); }

    private void load() {
        if (read(file)) return;
        read(backup());
    }
    private boolean read(Path path) {
        try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Properties t = new Properties();
            t.load(r);
            if (!"1".equals(t.getProperty("version"))) return false;
            p.clear(); p.putAll(t);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }
    private Path backup() { return file.resolveSibling(file.getFileName() + ".bak"); }

    public void save() {
        if (!dirty) return;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            p.setProperty("version", "1");
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) { p.store(w, "VeloClient"); }
            if (Files.exists(file)) Files.copy(file, backup(), StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException e) {
            System.err.println("[VeloClient] config save failed: " + e);
        }
    }

    public String get(String k, String d) { return p.getProperty(k, d); }
    public boolean getBool(String k, boolean d) {
        String v = p.getProperty(k);
        return v == null ? d : v.equals("true");
    }
    public float getFloat(String k, float d, float min, float max) {
        try {
            float v = Float.parseFloat(p.getProperty(k, ""));
            return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : d;
        } catch (NumberFormatException e) { return d; }
    }
    public void set(String k, Object v) {
        String s = String.valueOf(v);
        if (!s.equals(p.put(k, s))) dirty = true;
    }
    public void remove(String k) { if (p.remove(k) != null) dirty = true; }

    public String export() {
        StringWriter w = new StringWriter();
        try { p.setProperty("version", "1"); p.store(w, "VeloClient"); } catch (IOException e) { throw new UncheckedIOException(e); }
        return w.toString();
    }
    /** Replaces everything; rejects text that is not a VeloClient export. */
    public boolean importText(String text) {
        try {
            Properties t = new Properties();
            t.load(new StringReader(text == null ? "" : text));
            if (!"1".equals(t.getProperty("version"))) return false;
            p.clear(); p.putAll(t); dirty = true;
            return true;
        } catch (IOException | IllegalArgumentException e) { return false; }
    }
}
