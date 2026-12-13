package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.social.Messaging;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerChatMixin {
    @Inject(
            method =
                    "sendMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/ChatType;Ljava/util/UUID;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void amu$filterChat(Component message, ChatType type, UUID sender, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (sender == null || sender.equals(Util.NIL_UUID) || sender.equals(self.getUUID())) {
            return;
        }
        if (Messaging.isIgnoring(self.getUUID(), sender)) {
            ci.cancel();
            return;
        }
        if (message instanceof TranslatableComponent translatable
                && translatable.getKey().equals("commands.message.display.incoming")) {
            Messaging.recordPartner(self.getUUID(), sender);
        }
    }
}
