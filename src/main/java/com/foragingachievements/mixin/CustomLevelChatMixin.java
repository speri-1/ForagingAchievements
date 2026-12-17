package com.foragingachievements.mixin;

import com.foragingachievements.ForagingClient;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
abstract class CustomLevelChatMixin {
    @ModifyVariable(method = {"addServerSystemMessage", "addPlayerMessage"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Component foragingAchievements$chatLevel(Component message) {
        return ForagingClient.displayLevel(message);
    }
}
