package com.foragingachievements.mixin;

import com.foragingachievements.ForagingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class CustomLevelNameMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
        + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void foragingAchievements$ownName(Avatar avatar, AvatarRenderState state, float delta, CallbackInfo ci) {
        if (avatar != Minecraft.getInstance().player || state.nameTag == null) return;
        state.nameTag = ForagingClient.displayLevel(state.nameTag);
    }
}
