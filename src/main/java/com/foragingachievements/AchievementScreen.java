package com.foragingachievements;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.foragingachievements.Achievement.Rarity;

import static com.foragingachievements.Achievement.GOALS;
import static com.foragingachievements.Progress.Metric.*;

final class AchievementScreen extends Screen {
    private static final int TEXT = 0xffedf6ef;
    private static final int MUTED = 0xffa7bcb3;
    private static final int MINT = 0xff8ee3b8;
    private static final int CARD_HEIGHT = 51;
    private static final int GAP = 5;
    private static final int GRID_TOP = 79;
    private final Progress progress;
    private EditBox search;
    private String query = "";
    private int status;
    private int rarity;
    private boolean choosingRarity;
    private final List<Button> rarityChoices = new ArrayList<>();
    private double scrollOffset;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int columns;

    AchievementScreen(Progress progress) {
        super(Component.literal("ForagingAchievements"));
        this.progress = progress;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(760, width - 8);
        panelHeight = Math.min(520, height - 8);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        columns = Math.clamp((panelWidth - 26) / 154, 1, 3);
        int x = left + 10;
        int filtersY = top + 60;

        search = new EditBox(font, x, filtersY - 21, panelWidth - 20, 18, Component.literal("Search achievements"));
        search.setHint(Component.literal("Search achievements..."));
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            scrollOffset = 0;
        });
        addRenderableWidget(search);

        int inner = panelWidth - 20;
        int slot = inner / 5;
        List<Button> tabs = new ArrayList<>();
        String[] tabNames = {"All", "Unlocked", "Locked"};
        for (int index = 0; index < tabNames.length; index++) {
            int destination = index;
            Button tab = button(x + index * slot, filtersY, slot - 3, tabNames[index], button -> {
                status = destination;
                for (Button sibling : tabs) sibling.active = sibling != button;
                scrollOffset = 0;
                setRarityMenu(false);
            });
            tab.active = status != index;
            tabs.add(tab);
        }
        Button rarityMenu = button(x + 3 * slot, filtersY, inner - 3 * slot, rarityLabel(),
            button -> setRarityMenu(!choosingRarity));
        rarityChoices.clear();
        int choiceWidth = (inner - 9) / 4;
        for (int index = 0; index <= Rarity.values().length; index++) {
            int selection = index;
            String name = index == 0 ? "Any" : Rarity.values()[index - 1].label();
            rarityChoices.add(button(x + (index % 4) * (choiceWidth + 3), top + 84 + index / 4 * 20,
                choiceWidth, name, button -> {
                    rarity = selection;
                    rarityMenu.setMessage(Component.literal(rarityLabel()));
                    scrollOffset = 0;
                    setRarityMenu(false);
                    setFocused(rarityMenu);
                }));
        }
        button(left + panelWidth - 28, top + 6, 18, "×", button -> onClose());
        setRarityMenu(choosingRarity);
    }

    private Button button(int x, int y, int w, String label, Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, w, 16).build());
    }

    private String rarityLabel() {
        return (rarity == 0 ? "Any rarity" : Rarity.values()[rarity - 1].label()) + " ▾";
    }

    private void setRarityMenu(boolean open) {
        choosingRarity = open;
        for (int index = 0; index < rarityChoices.size(); index++) {
            Button choice = rarityChoices.get(index);
            choice.visible = open;
            choice.active = open && index != rarity;
        }
    }

    private boolean unlocked(Achievement goal) {
        return goal.unlocked(progress);
    }

    private List<Achievement> visibleGoals() {
        String term = query.strip().toLowerCase(Locale.ROOT);
        List<Achievement> visible = new ArrayList<>();
        for (Achievement goal : GOALS) {
            if (status == 1 && !unlocked(goal) || status == 2 && unlocked(goal)) continue;
            if (rarity != 0 && goal.rarity().ordinal() != rarity - 1) continue;
            if (!(goal.name() + " " + goal.description()).toLowerCase(Locale.ROOT).contains(term)) continue;
            visible.add(goal);
        }
        return visible;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x690b1513);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xff253a31);
        graphics.fill(left + 1, top + 1, left + panelWidth - 1, top + panelHeight - 1, 0xff14221e);

        int x = left + 10;
        int count = (int) GOALS.stream().filter(this::unlocked).count();
        label(graphics, "ForagingAchievements", x, top + 8, panelWidth - 44, MINT);
        label(graphics, String.format(Locale.ROOT, "%d / %d unlocked  ·  %,d Tree Gifts",
            count, GOALS.size(), progress.get(TREES)), x, top + 22, panelWidth - 20, MUTED);
        bar(graphics, x, top + 33, panelWidth - 20, count / (double) GOALS.size(), MINT);
        if (choosingRarity) return;

        List<Achievement> visible = visibleGoals();
        int gridTop = top + GRID_TOP;
        int gridBottom = gridTop + viewportHeight();
        int maxScroll = maxScroll(visible.size());
        scrollOffset = Math.clamp(scrollOffset, 0, maxScroll);
        int cardWidth = (panelWidth - 26 - GAP * (columns - 1)) / columns;
        Achievement hovered = null;
        graphics.enableScissor(x, gridTop, left + panelWidth - 16, gridBottom);
        if (visible.isEmpty()) label(graphics, "No matching achievements", x, top + 88, panelWidth - 20, MUTED);
        for (int index = 0; index < visible.size(); index++) {
            int cardY = gridTop + (index / columns) * (CARD_HEIGHT + GAP) - (int) scrollOffset;
            if (cardY + CARD_HEIGHT <= gridTop) continue;
            if (cardY >= gridBottom) break;
            Achievement goal = visible.get(index);
            int cardX = x + (index % columns) * (cardWidth + GAP);
            drawGoal(graphics, goal, cardX, cardY, cardWidth);
            if (mouseX >= cardX && mouseX < cardX + cardWidth && mouseY >= Math.max(cardY, gridTop)
                && mouseY < Math.min(cardY + CARD_HEIGHT, gridBottom)) hovered = goal;
        }
        graphics.disableScissor();
        if (maxScroll > 0 && viewportHeight() > 0) {
            int railX = left + panelWidth - 12;
            int thumbHeight = Math.clamp(viewportHeight() * viewportHeight() / contentHeight(visible.size()),
                Math.min(12, viewportHeight()), viewportHeight());
            int thumbY = gridTop + (int) ((viewportHeight() - thumbHeight) * scrollOffset / maxScroll);
            graphics.fill(railX, gridTop, railX + 3, gridBottom, 0xff395047);
            graphics.fill(railX, thumbY, railX + 3, thumbY + thumbHeight, MINT);
        }
        if (hovered != null) {
            List<Component> details = new ArrayList<>();
            details.add(Component.literal(hovered.name()));
            details.add(Component.literal(hovered.description()));
            details.add(Component.literal(formatValue(hovered, progress.get(hovered.metric()))));
            var current = switch (hovered.metric()) {
                case TIMBER_BEST -> TIMBER_CURRENT;
                case CHAMELEON_BEST -> CHAMELEON_CURRENT;
                case FULL_CUT_BEST -> FULL_CUT_CURRENT;
                default -> null;
            };
            if (current != null) {
                details.add(Component.literal("Current streak  " + progress.get(current)));
            }
            graphics.setComponentTooltipForNextFrame(font, details, mouseX, mouseY);
        }
    }

    private int viewportHeight() {
        return Math.max(0, panelHeight - GRID_TOP - 10);
    }

    private int contentHeight(int count) {
        int rows = (count + columns - 1) / columns;
        return Math.max(0, rows * (CARD_HEIGHT + GAP) - GAP);
    }

    private int maxScroll(int count) {
        return Math.max(0, contentHeight(count) - viewportHeight());
    }

    private void drawGoal(GuiGraphicsExtractor graphics, Achievement goal, int x, int y, int w) {
        boolean done = unlocked(goal);
        int color = goal.rarity().color;
        long value = progress.get(goal.metric());
        graphics.fill(x, y, x + w, y + CARD_HEIGHT, done ? 0xff294739 : 0xff1e312b);
        graphics.fill(x, y, x + 2, y + CARD_HEIGHT, color);
        label(graphics, goal.name(), x + 7, y + 5, w - 14, TEXT);
        label(graphics, goal.description(), x + 7, y + 17, w - 14, MUTED);
        label(graphics, goal.rarity().label(), x + 7, y + 30, w - 14, color);
        String amount = done ? "Unlocked" : formatValue(goal, value);
        int amountX = x + w - font.width(amount) - 7;
        if (amountX > x + 12 + font.width(goal.rarity().label())) {
            label(graphics, amount, amountX, y + 30, w - 14, TEXT);
        }
        bar(graphics, x + 7, y + 44, w - 14, value / (double) goal.target(), color);
    }

    private static String formatValue(Achievement goal, long value) {
        if (goal.metric() == SECONDS) {
            return String.format(Locale.ROOT, "%dh %02dm / %,dh", value / 3600, value / 60 % 60, goal.target() / 3600);
        }
        return String.format(Locale.ROOT, "%,d / %,d", value, goal.target());
    }

    private void label(GuiGraphicsExtractor graphics, String text, int x, int y, int space, int color) {
        String visible = font.width(text) > space ? font.plainSubstrByWidth(text, Math.max(0, space - 6)) + "…" : text;
        graphics.text(font, visible, x, y, color, false);
    }

    private static void bar(GuiGraphicsExtractor graphics, int x, int y, int w, double ratio, int color) {
        graphics.fill(x, y, x + w, y + 2, 0xff395047);
        graphics.fill(x, y, x + (int) (w * Math.clamp(ratio, 0, 1)), y + 2, color);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (!choosingRarity && mouseX >= left && mouseX < left + panelWidth && mouseY >= top + GRID_TOP
            && mouseY < top + GRID_TOP + viewportHeight() && vertical != 0) {
            scrollOffset = Math.clamp(scrollOffset - vertical * 24, 0, maxScroll(visibleGoals().size()));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public void onClose() {
        if (choosingRarity) {
            setRarityMenu(false);
        } else {
            super.onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
