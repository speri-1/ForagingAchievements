package com.foragingachievements.mixin;

import com.foragingachievements.ForagingClient;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Support third-person nametag mods that read the player name directly.
@Mixin(Player.class)
abstract class CustomLevelPlayerMixin {
    @ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
    private Component foragingAchievements$ownDisplayName(Component name) {
        var client = Minecraft.getInstance();
        return client != null && (Object) this == client.player ? ForagingClient.displayLevel(name) : name;
    }
}
