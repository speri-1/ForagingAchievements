package com.foragingachievements;

import java.util.EnumMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static com.foragingachievements.Progress.Metric.*;

final class GiftTracker {
    private static final long GIFT_WINDOW = TimeUnit.SECONDS.toNanos(3);
    private static final long TIMBER_WINDOW = TimeUnit.SECONDS.toNanos(20);
    private static final long ACTIVE_WINDOW = TimeUnit.SECONDS.toNanos(90);
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9A-FK-ORX]|\\p{Cf}");
    private static final Pattern CUT = Pattern.compile("You helped cut (\\d+(?:[.,]\\d+)?)% of the (Fig|Mangrove|Helix) Tree\\.");
    private static final Pattern TIMBER_NOTICE = Pattern.compile("TIMBER! You felled the entire (Fig|Mangrove|Helix) Tree!");
    private static final Pattern SHARD = Pattern.compile("(Chameleon|Hummingbird) Shard(?: \\(.*\\))?");
    private static final Pattern DIVIDER = Pattern.compile("▬{10,}");
    private final EnumMap<Progress.Metric, Long> timberAt = new EnumMap<>(Progress.Metric.class);

    private long openedAt;
    private long lastGift;
    private long remainder;
    private boolean open;
    private Progress.Metric tree;
    private boolean chameleon;
    private boolean hummingbird;
    private boolean fullCut;

    void receive(Progress progress, String raw, long now) {
        expire(progress, now);
        for (String part : raw.split("\\R")) {
            String line = FORMATTING.matcher(part).replaceAll("").replace('\u00a0', ' ').strip();
            var timber = TIMBER_NOTICE.matcher(line);
            if (timber.matches()) {
                Progress.Metric type = treeType(timber.group(1));
                timberAt.put(type, now);
                progress.add(TIMBER, 1);
                continue;
            }
            if (line.equals("TREE GIFT")) {
                finish(progress);
                openedAt = now;
                open = true;
            } else if (open) {
                var cut = CUT.matcher(line);
                var shard = SHARD.matcher(line);
                if (cut.matches()) {
                    tree = treeType(cut.group(2));
                    fullCut = Double.parseDouble(cut.group(1).replace(',', '.')) == 100;
                } else if (shard.matches()) {
                    chameleon |= shard.group(1).equals("Chameleon");
                    hummingbird |= shard.group(1).equals("Hummingbird");
                } else if (DIVIDER.matcher(line).matches()) {
                    finish(progress);
                }
            }
        }
    }

    void expire(Progress progress, long now) {
        if (open && now - openedAt >= GIFT_WINDOW) finish(progress);
    }

    void leave(Progress progress) {
        finish(progress);
        timberAt.clear();
        lastGift = 0;
    }

    private void finish(Progress progress) {
        if (open && tree != null) {
            progress.add(TREES, 1);
            progress.add(tree, 1);
            if (chameleon) progress.add(CHAMELEON, 1);
            if (hummingbird) progress.add(HUMMINGBIRD, 1);
            if (fullCut) progress.add(FULL_CUT, 1);
            progress.streak(CHAMELEON_CURRENT, CHAMELEON_BEST, chameleon);
            progress.streak(FULL_CUT_CURRENT, FULL_CUT_BEST, fullCut);

            Long proc = timberAt.remove(tree);
            progress.streak(TIMBER_CURRENT, TIMBER_BEST,
                proc != null && proc <= openedAt && openedAt - proc <= TIMBER_WINDOW);

            long gap = openedAt - lastGift;
            if (lastGift != 0 && gap > 0 && gap <= ACTIVE_WINDOW) {
                remainder += gap;
                progress.add(SECONDS, TimeUnit.NANOSECONDS.toSeconds(remainder));
                remainder %= TimeUnit.SECONDS.toNanos(1);
            }
            lastGift = openedAt;
        }
        open = false;
        tree = null;
        chameleon = false;
        hummingbird = false;
        fullCut = false;
    }

    private static Progress.Metric treeType(String type) {
        return switch (type) {
            case "Fig" -> FIG;
            case "Mangrove" -> MANGROVE;
            case "Helix" -> HELIX;
            default -> throw new IllegalArgumentException(type);
        };
    }
}
