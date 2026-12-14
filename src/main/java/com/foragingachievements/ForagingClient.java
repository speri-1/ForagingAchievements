package com.foragingachievements;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class ForagingClient implements ClientModInitializer {
    private enum Menu { ACHIEVEMENTS, RESET }

    private static ForagingClient instance;
    private GiftTracker tracker = new GiftTracker();
    private Progress progress;
    private UnlockEffects unlockEffects;
    private ClientLevel level;
    private Menu pendingMenu;
    private int ticks;

    @Override
    public void onInitializeClient() {
        instance = this;
        Minecraft client = Minecraft.getInstance();
        var configFolder = FabricLoader.getInstance().getConfigDir().resolve("ForagingAchievements");
        progress = new Progress(configFolder.resolve(client.getUser().getProfileId() + ".properties"));
        ReleaseUpdater updater = new ReleaseUpdater(configFolder);
        updater.start();
        unlockEffects = new UnlockEffects(progress);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("foraging-achievements", "unlocks"),
            (graphics, delta) -> unlockEffects.draw(graphics, client, System.nanoTime()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, minecraft) -> {
            finishSession();
            pendingMenu = null;
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> {
            finishSession();
            updater.installOnExit();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            for (String command : new String[]{"foragingachievements", "fa"}) {
                dispatcher.register(ClientCommands.literal(command)
                    .executes(context -> {
                        pendingMenu = Menu.ACHIEVEMENTS;
                        return 1;
                    })
                    .then(ClientCommands.literal("reset").executes(context -> {
                        pendingMenu = Menu.RESET;
                        return 1;
                    }))
                    .then(ClientCommands.literal("help").executes(context -> {
                        var source = context.getSource();
                        source.sendFeedback(Component.literal("ForagingAchievements commands").withColor(0x8ee3b8));
                        source.sendFeedback(Component.literal("/fa  ").withColor(0x8ee3b8)
                            .append(Component.literal("Open the achievement screen").withColor(0xeff6f0)));
                        source.sendFeedback(Component.literal("/fa reset  ").withColor(0x8ee3b8)
                            .append(Component.literal("Open the reset confirmation").withColor(0xeff6f0)));
                        return 1;
                    })));
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            updateLevel(minecraft.level);
            long now = System.nanoTime();
            tracker.expire(progress, now);
            unlockEffects.check(progress);
            unlockEffects.tick(minecraft, now);
            if (++ticks == 100) {
                progress.save();
                ticks = 0;
            }
            if (pendingMenu != null) {
                Menu menu = pendingMenu;
                pendingMenu = null;
                if (menu == Menu.RESET) {
                    minecraft.gui.setScreen(new ResetScreen(() -> {
                        if (!progress.reset()) return false;
                        tracker = new GiftTracker();
                        unlockEffects.reset();
                        minecraft.gui.setScreen(new AchievementScreen(progress));
                        return true;
                    }));
                } else {
                    minecraft.gui.setScreen(new AchievementScreen(progress));
                }
            }
        });
    }

    public static void receive(Component message) {
        Minecraft client = Minecraft.getInstance();
        // Proxy redirects can change the hostname. Identify Galatea gifts by their server messages.
        if (instance == null || client.getCurrentServer() == null || client.level == null) return;
        instance.updateLevel(client.level);
        instance.tracker.receive(instance.progress, message.getString(), System.nanoTime());
    }

    private void updateLevel(ClientLevel nextLevel) {
        if (level == nextLevel) return;
        finishSession();
        level = nextLevel;
    }

    private void finishSession() {
        tracker.leave(progress);
        progress.save();
        level = null;
    }
}
