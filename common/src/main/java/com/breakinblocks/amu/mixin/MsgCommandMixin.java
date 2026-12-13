package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import java.util.Collection;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.MsgCommand;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MsgCommand.class)
public abstract class MsgCommandMixin {
    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
    private static void amu$checkMute(
            CommandSourceStack source,
            Collection<ServerPlayer> targets,
            Component message,
            CallbackInfoReturnable<Integer> cir) {
        if (source.getEntity() instanceof ServerPlayer sender
                && PlayerDataStore.get(sender.getUUID())
                        .map(PlayerData::isMuted)
                        .orElse(false)) {
            source.sendFailure(
                    Translations.translatable("amu.mute.you_are_muted").withStyle(ChatFormatting.RED));
            cir.setReturnValue(0);
        }
    }
}
