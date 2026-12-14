package com.foragingachievements;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

final class UnlockEffects {
    private static final long DURATION = 3_200_000_000L;
    private static final long SLIDE = 330_000_000L;
    private static final long NOTE_INTERVAL = 140_000_000L;
    private static final int HEIGHT = 46;

    private record Fanfare(SoundEvent sound, int... notes) {}

    private static final Fanfare[] FANFARES = {
        new Fanfare(SoundEvents.NOTE_BLOCK_HARP.value(), 0, 7),
        new Fanfare(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0, 4, 7),
        new Fanfare(SoundEvents.NOTE_BLOCK_BELL.value(), 0, 7, 12),
        new Fanfare(SoundEvents.NOTE_BLOCK_CHIME.value(), 0, 4, 7, 12),
        new Fanfare(SoundEvents.NOTE_BLOCK_PLING.value(), 0, 7, 12, 16),
        new Fanfare(SoundEvents.NOTE_BLOCK_CHIME.value(), 0, 7, 11, 14, 19),
        new Fanfare(SoundEvents.NOTE_BLOCK_BELL.value(), 0, 4, 7, 12, 16, 19)
    };

    private final Set<Achievement> seen = new HashSet<>();
    private final ArrayDeque<Achievement> pending = new ArrayDeque<>();
    private Achievement active;
    private long start;
    private long nextNoteAt;
    private int nextNote;

    UnlockEffects(Progress progress) {
        for (Achievement achievement : Achievement.GOALS) {
            if (achievement.unlocked(progress)) seen.add(achievement);
        }
    }

    void reset() {
        seen.clear();
        pending.clear();
        active = null;
    }

    void check(Progress progress) {
        boolean changed = false;
        for (Achievement achievement : Achievement.GOALS) {
            if (achievement.unlocked(progress) && seen.add(achievement)) {
                pending.addLast(achievement);
                changed = true;
            }
        }
        if (changed) progress.save();
    }

    void tick(Minecraft client, long now) {
        if (client.level == null) {
            active = null;
            return;
        }
        if (active != null && now - start >= DURATION) active = null;
        if (active == null && !pending.isEmpty()) {
            active = pending.removeFirst();
            start = now;
            nextNoteAt = now;
            nextNote = 0;
            int color = active.rarity().color & 0xffffff;
            client.gui.chatListener().handleSystemMessage(
                Component.literal("[Foraging] ").withColor(color)
                    .append(Component.literal("Achievement unlocked  ").withColor(0xebf2ee))
                    .append(Component.literal(active.name()).withColor(color))
                    .append(Component.literal(" (" + active.rarity().label() + ")").withColor(0xa7bcb3)),
                true);
        }
        if (active == null) return;
        Fanfare fanfare = FANFARES[active.rarity().ordinal()];
        if (nextNote < fanfare.notes().length && now >= nextNoteAt) {
            float pitch = (float) Math.pow(2, (fanfare.notes()[nextNote++] - 5) / 12.0);
            client.getSoundManager().play(SimpleSoundInstance.forUI(fanfare.sound(), pitch, 0.45f));
            nextNoteAt = now + NOTE_INTERVAL;
        }
    }

    void draw(GuiGraphicsExtractor graphics, Minecraft client, long now) {
        if (active == null || now - start >= DURATION) return;
        long elapsed = now - start;
        double slide = Math.clamp(Math.min(elapsed, DURATION - elapsed) / (double) SLIDE, 0, 1);
        double eased = 1 - (1 - slide) * (1 - slide) * (1 - slide);
        int width = Math.min(224, graphics.guiWidth() - 12);
        int left = (graphics.guiWidth() - width) / 2;
        int top = -HEIGHT + (int) ((HEIGHT + 8) * eased);
        int right = left + width;
        int color = active.rarity().color;
        graphics.fill(left + 2, top + 3, right + 2, top + HEIGHT + 3, 0x80000000);
        graphics.fill(left, top, right, top + HEIGHT, 0xff314c40);
        graphics.fill(left + 1, top + 1, right - 1, top + HEIGHT - 1, 0xff14251f);
        graphics.fill(left + 1, top + 1, left + 4, top + HEIGHT - 1, color);
        graphics.text(client.font, "Achievement unlocked", left + 11, top + 6, color, false);
        graphics.text(client.font, client.font.plainSubstrByWidth(active.name(), width - 21),
            left + 11, top + 18, 0xfff5fff9, false);
        graphics.text(client.font, active.rarity().label(), left + 11, top + 30, 0xffb2c8bc, false);
        int remaining = (int) ((width - 2) * (1 - elapsed / (double) DURATION));
        graphics.fill(left + 1, top + HEIGHT - 2, left + 1 + remaining, top + HEIGHT - 1, color);
    }
}
