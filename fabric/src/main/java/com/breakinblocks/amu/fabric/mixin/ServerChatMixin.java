package com.breakinblocks.amu.fabric.mixin;

import com.breakinblocks.amu.events.ServerEvents;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.network.TextFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerChatMixin {
    @Shadow
    public net.minecraft.server.level.ServerPlayer player;

    @Inject(
            method = "handleChat(Lnet/minecraft/server/network/TextFilter$FilteredText;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void amu$filterChat(TextFilter.FilteredText text, CallbackInfo ci) {
        if (!ServerEvents.onChat(player, text.getRaw())) {
            ci.cancel();
        }
    }
}
