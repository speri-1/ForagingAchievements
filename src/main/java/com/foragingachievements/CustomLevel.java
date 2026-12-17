package com.foragingachievements;

import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

final class CustomLevel {
    // Only match a sender prefix, never a level quoted inside a chat message.
    private static final Pattern PREFIX = Pattern.compile(
        "^\\s*(?:[A-Za-z ]+ > )?\\[\\d+\\]\\s*(?:\\[[^\\]\\r\\n]+\\]\\s*)*([A-Za-z0-9_]+)");

    static int color(int level) {
        if (level < 200) return 0x55ff55;
        if (level < 320) return 0x55ffff;
        if (level < 400) return 0xaa00aa;
        if (level < 440) return 0xffaa00;
        if (level < 480) return 0xff5555;
        return 0xaa0000;
    }

    static Component badge(int level) {
        return Component.literal("[").append(Component.literal(Integer.toString(level)).withColor(color(level))).append("]");
    }

    static Component replace(Component original, String name, int level) {
        String text = original.getString();
        var match = PREFIX.matcher(text);
        if (!match.find() || !name.equalsIgnoreCase(match.group(1))) return original;
        int start = text.indexOf('[') + 1;
        int end = text.indexOf(']');
        return replaceDigits(original, level, start, end);
    }

    private static final Pattern TAG_LEVEL = Pattern.compile("\\[(?:\u00a7.)*([0-9]+)(?:\u00a7.)*\\]");

    // The renderer already identified the local player. Badges and nicknames can surround the level.
    static Component nameTag(Component original, int level) {
        var match = TAG_LEVEL.matcher(original.getString());
        if (!match.find()) return original;
        return replaceDigits(original, level, match.start(1), match.end(1));
    }

    private static Component replaceDigits(Component original, int level, int start, int end) {
        var result = Component.empty();
        int[] offset = {0};
        original.visit((style, part) -> {
            int from = offset[0];
            int to = offset[0] += part.length();
            if (from < start) result.append(Component.literal(part.substring(0, Math.min(to, start) - from)).setStyle(style));
            if (from <= start && start < to) result.append(Component.literal(Integer.toString(level)).setStyle(style.withColor(color(level))));
            if (to > end) result.append(Component.literal(part.substring(Math.max(0, end - from))).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }
}
