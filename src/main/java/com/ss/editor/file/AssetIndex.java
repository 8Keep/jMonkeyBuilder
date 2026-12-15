package com.ss.editor.file;

import java.nio.file.Path;
import java.util.*;

/** A project-relative name index. Queries never touch the filesystem or allocate a result per match. */
public final class AssetIndex {
    private record Entry(String name, String folded, int basename) {
        Entry(String name) {
            this(name, name.toLowerCase(Locale.ROOT), name.lastIndexOf('/') + 1);
        }

        int rank(String query, String[] terms) {
            if (query.isEmpty()) return 0;
            for (String term : terms) {
                if (!folded.contains(term)) return -1;
            }
            if (folded.equals(query)) return 0;
            if (folded.startsWith(query, basename)) return folded.length() == basename + query.length() ? 0 : 1;
            return folded.indexOf(terms[0], basename) >= 0 ? 2 : 3;
        }
    }

    private final Map<Path, Entry> files = new HashMap<>();
    private final Set<String> definitions = new TreeSet<>();
    private Entry[] ordered;

    public synchronized int size() { return files.size(); }
    public synchronized List<String> materialDefinitions() { return List.copyOf(definitions); }

    /** Share an immutable array across keystrokes. Never hold the watcher lock while matching. */
    private synchronized Entry[] snapshot() {
        if (ordered == null) {
            var entries = files.values().toArray(Entry[]::new);
            Arrays.sort(entries, Comparator.comparing(Entry::folded).thenComparing(Entry::name));
            ordered = entries;
        }
        return ordered;
    }

    /** The watcher supplies normalized paths relative to the watched root. */
    public synchronized boolean add(Path relative) {
        if (files.containsKey(relative)) return false;
        ordered = null;
        String name = relative.toString().replace('\\', '/');
        if (name.endsWith(".j3md")) definitions.add(name);
        files.put(relative, new Entry(name));
        return true;
    }

    public synchronized void remove(Path relative, boolean directory) {
        ordered = null;
        if (directory) {
            files.keySet().removeIf(path -> path.startsWith(relative));
            String prefix = relative.toString().replace('\\', '/') + "/";
            definitions.removeIf(name -> name.startsWith(prefix));
        } else {
            Entry removed = files.remove(relative);
            if (removed != null) definitions.remove(removed.name());
        }
    }

    public List<String> search(String input, int limit) {
        if (limit <= 0) return List.of();
        String query = input.strip().toLowerCase(Locale.ROOT).replace('\\', '/');
        String[] terms = query.split("\\s+");
        // One bounded bucket per relevance tier. Snapshot order breaks ties without a per-hit sort.
        List<List<String>> ranks = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Entry entry : snapshot()) {
            int rank = entry.rank(query, terms);
            if (rank < 0) continue;
            var bucket = ranks.get(rank);
            if (bucket.size() < limit) bucket.add(entry.name());
            if (rank == 0 && bucket.size() == limit) break;
        }
        return ranks.stream().flatMap(List::stream).limit(limit).toList();
    }
}
