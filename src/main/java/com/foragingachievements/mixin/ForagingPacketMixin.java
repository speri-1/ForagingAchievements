package com.foragingachievements.mixin;

import com.foragingachievements.ForagingClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPacketListener.class, priority = 1600)
abstract class ForagingPacketMixin {
    private static final String ON_CLIENT_THREAD =
        "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread("
        + "Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;"
        + "Lnet/minecraft/network/PacketProcessor;)V";

    @Inject(method = "handleSystemChat", at = @At(value = "INVOKE", target = ON_CLIENT_THREAD, shift = At.Shift.AFTER))
    private void foragingAchievements$systemChat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        if (!packet.overlay()) ForagingClient.receive(packet.content());
    }

    @Inject(method = "handleDisguisedChat", at = @At(value = "INVOKE", target = ON_CLIENT_THREAD, shift = At.Shift.AFTER))
    private void foragingAchievements$disguisedChat(ClientboundDisguisedChatPacket packet, CallbackInfo ci) {
        ForagingClient.receive(packet.message());
    }
}
