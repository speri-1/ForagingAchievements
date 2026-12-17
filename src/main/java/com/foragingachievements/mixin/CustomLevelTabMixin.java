package com.foragingachievements.mixin;

import com.foragingachievements.ForagingClient;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
abstract class CustomLevelTabMixin {
    @ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
    private Component foragingAchievements$tabLevel(Component name) {
        return ForagingClient.displayLevel(name);
    }
}
