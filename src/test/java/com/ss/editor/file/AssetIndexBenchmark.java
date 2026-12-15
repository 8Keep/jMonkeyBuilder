package com.ss.editor.file;

import java.nio.file.*;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Standalone diagnostic. Times exclude dataset creation, cleanup and UI rendering. */
public final class AssetIndexBenchmark {
    public static void main(String[] args) throws Exception {
        Path project = Files.createTempDirectory("editor-index-");
        try (var watcher = new AssetWatcher(project)) {
            for (int pack = 0; pack < 100; pack++) {
                Path directory = Files.createDirectory(project.resolve("pack-" + pack));
                for (int n = 0; n < 1000; n++) Files.createFile(directory.resolve("mesh-" + n + ".j3o"));
            }
            long start = System.nanoTime();
            watcher.start(changes -> {});
            AssetIndex index = watcher.ready().get(2, TimeUnit.MINUTES);
            long scan = System.nanoTime() - start;
            if (index.size() != 100_000) throw new AssertionError("Index size " + index.size());
            start = System.nanoTime();
            index.search("mesh", 50);
            long first = System.nanoTime() - start;
            var queries = List.of("mesh", "mesh-1", "pack-82 mesh-14", "mesh-998.j3o", "missing");
            long[] samples = new long[100];
            for (int i = 0; i < samples.length + 20; i++) {
                String query = queries.get(i % queries.size());
                start = System.nanoTime();
                var matches = index.search(query, 50);
                long elapsed = System.nanoTime() - start;
                if (matches.isEmpty() != query.equals("missing")) throw new AssertionError(query);
                if (i >= 20) samples[i - 20] = elapsed;
            }
            Arrays.sort(samples);
            System.out.printf("Indexed %,d assets in %.1f ms. First query %.2f ms. Warm query p50 %.2f ms, p95 %.2f ms%n",
                    index.size(), scan / 1e6, first / 1e6, samples[49] / 1e6, samples[94] / 1e6);
        } finally {
            try (var paths = Files.walk(project)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }
}
