package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.moderation.VanishManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityTrackerEntry.class)
public abstract class EntityTrackerEntryMixin {
    @Shadow
    public Entity myEntity;

    @Shadow
    public abstract void removePlayerFromTracker(EntityPlayerMP player);

    @Inject(method = "tryStartWachingThis", at = @At("HEAD"), cancellable = true)
    private void amu$hideVanished(EntityPlayerMP player, CallbackInfo ci) {
        if (myEntity != player && !VanishManager.canSee(player, myEntity)) {
            removePlayerFromTracker(player);
            ci.cancel();
        }
    }
}
