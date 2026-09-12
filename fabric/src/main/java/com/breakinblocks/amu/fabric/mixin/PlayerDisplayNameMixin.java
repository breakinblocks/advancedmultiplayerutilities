package com.breakinblocks.amu.fabric.mixin;

import com.breakinblocks.amu.events.ServerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerDisplayNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void amu$decorateDisplayName(CallbackInfoReturnable<Component> cir) {
        if ((Object) this instanceof ServerPlayer player) {
            Component original = cir.getReturnValue();
            Component decorated = ServerEvents.decorateDisplayName(player, original);
            if (decorated != original) {
                cir.setReturnValue(decorated);
            }
        }
    }
}
