package com.foragingachievements;

import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ResetScreen extends Screen {
    private final BooleanSupplier reset;
    private final long readyAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
    private Button confirm;
    private boolean failed;
    private int panelWidth;
    private int left;
    private int top;

    ResetScreen(BooleanSupplier reset) {
        super(Component.literal("Reset ForagingAchievements?"));
        this.reset = reset;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 8, 284);
        left = (width - panelWidth) / 2;
        top = (height - 94) / 2;
        int buttonWidth = (panelWidth - 30) / 2;
        confirm = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (remainingSeconds() == 0) failed = !reset.getAsBoolean();
        }).bounds(left + 10, top + 64, buttonWidth, 20).build());
        Button cancel = addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
            .bounds(left + panelWidth - buttonWidth - 10, top + 64, buttonWidth, 20).build());
        setInitialFocus(cancel);
        tick();
    }

    private long remainingSeconds() {
        return Math.ceilDiv(Math.max(0, readyAt - System.nanoTime()), TimeUnit.SECONDS.toNanos(1));
    }

    @Override
    public void tick() {
        long remaining = remainingSeconds();
        confirm.active = remaining == 0;
        confirm.setMessage(Component.literal(remaining == 0 ? "Yes, reset" : "Yes, reset (" + remaining + ")"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xa00b1513);
        graphics.fill(left, top, left + panelWidth, top + 94, 0xff395047);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + 93, 0xff14221e);
        centered(graphics, title.getString(), top + 10, 0xffedf6ef);
        centered(graphics, "Erase all achievements, counters, and streaks.", top + 28, 0xffa7bcb3);
        centered(graphics, failed ? "Could not save. Progress is intact." : "This reset is permanent.",
            top + 43, 0xffffb2a6);
    }

    private void centered(GuiGraphicsExtractor graphics, String text, int y, int color) {
        String visible = font.plainSubstrByWidth(text, panelWidth - 16);
        graphics.text(font, visible, (width - font.width(visible)) / 2, y, color, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
