package com.foragingachievements;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.foragingachievements.Progress.Metric.*;

record Achievement(String name, String description, Progress.Metric metric, long target, Rarity rarity) {
    enum Rarity {
        COMMON(0xffc6d5cf), UNCOMMON(0xff83d99a), RARE(0xff84bafa), EPIC(0xffc79df7),
        LEGENDARY(0xffffca72), MYTHIC(0xfff4a4d2), DIVINE(0xff83efe0);

        final int color;

        Rarity(int color) {
            this.color = color;
        }

        String label() {
            String lower = name().toLowerCase(Locale.ROOT);
            return name().charAt(0) + lower.substring(1);
        }
    }

    boolean unlocked(Progress progress) {
        return progress.get(metric) >= target;
    }
    static final List<Achievement> GOALS = List.of(
        new Achievement("First Clearing", "Obtain 100 Tree Gifts", TREES, 100, Rarity.COMMON),
        new Achievement("Forest Regular", "Obtain 1,000 Tree Gifts", TREES, 1_000, Rarity.RARE),
        new Achievement("Forest Legacy", "Obtain 10,000 Tree Gifts", TREES, 10_000, Rarity.LEGENDARY),
        new Achievement("Galatea Lumber Baron", "Obtain 25,000 Tree Gifts", TREES, 25_000, Rarity.MYTHIC),
        new Achievement("Fig Grove", "Earn 100 Fig Tree Gifts", FIG, 100, Rarity.UNCOMMON),
        new Achievement("Figwood Forester", "Earn 1,000 Fig Tree Gifts", FIG, 1_000, Rarity.RARE),
        new Achievement("Marsh Keeper", "Earn 100 Mangrove Tree Gifts", MANGROVE, 100, Rarity.UNCOMMON),
        new Achievement("Marsh Warden", "Earn 1,000 Mangrove Tree Gifts", MANGROVE, 1_000, Rarity.RARE),
        new Achievement("Canyon Cutter", "Earn 100 Helix Tree Gifts", HELIX, 100, Rarity.UNCOMMON),
        new Achievement("Helix Harvester", "Earn 1,000 Helix Tree Gifts", HELIX, 1_000, Rarity.RARE),
        new Achievement("One-Person Crew", "Cut 100% of a gift tree", FULL_CUT, 1, Rarity.COMMON),
        new Achievement("Solo Forester", "Cut 100% of 100 gift trees", FULL_CUT, 100, Rarity.RARE),
        new Achievement("Solo Sawmill", "Cut 100% of 1,000 gift trees", FULL_CUT, 1_000, Rarity.EPIC),
        new Achievement("All Mine", "Cut 100% of 10 consecutive gift trees", FULL_CUT_BEST, 10, Rarity.RARE),
        new Achievement("An Axe to Grind", "Cut 100% of 50 consecutive gift trees", FULL_CUT_BEST, 50, Rarity.EPIC),
        new Achievement("Hidden in the Canopy", "Get a Chameleon Shard from a Tree Gift", CHAMELEON, 1, Rarity.LEGENDARY),
        new Achievement("Camouflage Collector", "Find Chameleon in 10 Tree Gifts", CHAMELEON, 10, Rarity.MYTHIC),
        new Achievement("Chameleon B2B", "Find Chameleon in 2 consecutive gifts", CHAMELEON_BEST, 2, Rarity.MYTHIC),
        new Achievement("Chameleon B2B2B", "Find Chameleon in 3 consecutive gifts", CHAMELEON_BEST, 3, Rarity.DIVINE),
        new Achievement("Chameleon B2B2B2B", "Find Chameleon in 4 consecutive gifts", CHAMELEON_BEST, 4, Rarity.DIVINE),
        new Achievement("Wings in the Branches", "Get a Hummingbird Shard from a Tree Gift", HUMMINGBIRD, 1, Rarity.EPIC),
        new Achievement("Canopy Flock", "Find Hummingbird in 10 Tree Gifts", HUMMINGBIRD, 10, Rarity.LEGENDARY),
        new Achievement("Timber!", "Trigger your first Timber", TIMBER, 1, Rarity.RARE),
        new Achievement("Felling Spree", "Trigger Timber 25 times", TIMBER, 25, Rarity.EPIC),
        new Achievement("The Trees Remember", "Trigger Timber 100 times", TIMBER, 100, Rarity.LEGENDARY),
        new Achievement("Timber B2B", "Trigger Timber on 2 consecutive gift trees", TIMBER_BEST, 2, Rarity.EPIC),
        new Achievement("Timber B2B2B", "Trigger Timber on 3 consecutive gift trees", TIMBER_BEST, 3, Rarity.LEGENDARY),
        new Achievement("Timber B2B2B2B", "Trigger Timber on 4 consecutive gift trees", TIMBER_BEST, 4, Rarity.DIVINE),
        new Achievement("Trailhead", "Forage for 1 hour", SECONDS, 3_600, Rarity.COMMON),
        new Achievement("Woodland Wanderer", "Forage for 10 hours", SECONDS, 36_000, Rarity.UNCOMMON),
        new Achievement("Deep Roots", "Forage for 100 hours", SECONDS, 360_000, Rarity.EPIC),
        new Achievement("Ancient Canopy", "Forage for 1,000 hours", SECONDS, 3_600_000, Rarity.DIVINE)
    ).stream().sorted(Comparator.comparing(Achievement::rarity)).toList();

}
