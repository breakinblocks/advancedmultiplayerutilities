package com.breakinblocks.amu.fabric.mixin;

import com.breakinblocks.amu.events.ServerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerHurtMixin {
    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void amu$onHurt(DamageSource source, float amount, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            ServerEvents.onHurt(player, amount);
        }
    }
}
