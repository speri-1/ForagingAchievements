package com.foragingachievements;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Properties;

import org.slf4j.LoggerFactory;

final class Progress {
    enum Metric {
        TREES, FIG, MANGROVE, HELIX, CHAMELEON, CHAMELEON_BEST, CHAMELEON_CURRENT,
        TIMBER, TIMBER_BEST, TIMBER_CURRENT, SECONDS, HUMMINGBIRD, FULL_CUT, FULL_CUT_BEST, FULL_CUT_CURRENT
    }

    private final long[] values = new long[Metric.values().length];
    private final Path path;
    private boolean dirty;

    Progress(Path path) {
        this.path = path;
        if (!Files.isRegularFile(path)) return;
        try (var input = Files.newInputStream(path)) {
            Properties properties = new Properties();
            properties.load(input);
            for (Metric metric : Metric.values()) {
                values[metric.ordinal()] = Math.max(0, Long.parseLong(properties.getProperty(metric.name(), "0")));
            }
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("ForagingAchievements").warn("Could not read foraging progress", e);
        }
    }

    long get(Metric metric) {
        return values[metric.ordinal()];
    }

    void add(Metric metric, long amount) {
        set(metric, get(metric) + amount);
    }

    void streak(Metric current, Metric best, boolean hit) {
        set(current, hit ? get(current) + 1 : 0);
        set(best, Math.max(get(best), get(current)));
    }

    private void set(Metric metric, long value) {
        dirty |= get(metric) != value;
        values[metric.ordinal()] = value;
    }

    boolean reset() {
        long[] previous = values.clone();
        boolean wasDirty = dirty;
        Arrays.fill(values, 0);
        dirty = true;
        if (save()) return true;
        System.arraycopy(previous, 0, values, 0, values.length);
        dirty = wasDirty;
        return false;
    }

    boolean save() {
        if (!dirty) return true;
        Properties properties = new Properties();
        for (Metric metric : Metric.values()) {
            properties.setProperty(metric.name(), Long.toString(get(metric)));
        }
        try {
            Files.createDirectories(path.getParent());
            Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
            try (var output = Files.newOutputStream(temporary)) {
                properties.store(output, "ForagingAchievements");
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            return true;
        } catch (IOException e) {
            LoggerFactory.getLogger("ForagingAchievements").warn("Could not save foraging progress", e);
            return false;
        }
    }
}
