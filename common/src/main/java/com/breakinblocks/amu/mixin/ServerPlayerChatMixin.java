package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.social.Messaging;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerChatMixin {
    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void amu$filterChat(OutgoingChatMessage message, boolean filtered, ChatType.Bound bound, CallbackInfo ci) {
        if (!(message instanceof OutgoingChatMessage.Player playerMessage)) {
            return;
        }
        ServerPlayer self = (ServerPlayer) (Object) this;
        UUID sender = playerMessage.message().sender();
        if (sender.equals(self.getUUID())) {
            return;
        }
        if (Messaging.isIgnoring(self.getUUID(), sender)) {
            ci.cancel();
            return;
        }
        if (self.server
                .registryAccess()
                .registryOrThrow(Registries.CHAT_TYPE)
                .getResourceKey(bound.chatType())
                .filter(ChatType.MSG_COMMAND_INCOMING::equals)
                .isPresent()) {
            Messaging.recordPartner(self.getUUID(), sender);
        }
    }
}
