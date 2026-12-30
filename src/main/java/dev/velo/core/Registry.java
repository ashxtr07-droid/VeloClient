package dev.velo.core;

import java.util.*;

public final class Registry {
    private final Map<String, Feature> byId = new LinkedHashMap<>();

    public Feature add(Feature f) {
        if (byId.putIfAbsent(f.id, f) != null) throw new IllegalStateException("duplicate feature " + f.id);
        return f;
    }
    public Feature get(String id) { return byId.get(id); }
    public Collection<Feature> all() { return byId.values(); }

    /** category null = All. Results are alphabetical. */
    public List<Feature> query(Feature.Category category, String search) {
        String q = search.trim().toLowerCase(Locale.ROOT);
        List<Feature> out = new ArrayList<>();
        for (Feature f : byId.values()) {
            if (category != null && f.category != category) continue;
            if (!q.isEmpty() && !(f.name + " " + f.description).toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing(f -> f.name));
        return out;
    }
}
