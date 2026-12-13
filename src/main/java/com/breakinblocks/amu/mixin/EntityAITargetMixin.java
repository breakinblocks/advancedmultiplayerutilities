package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.moderation.VanishManager;
import javax.annotation.Nullable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityAITarget.class)
public abstract class EntityAITargetMixin {
    @Inject(
            method = "isSuitableTarget(Lnet/minecraft/entity/EntityLiving;Lnet/minecraft/entity/EntityLivingBase;ZZ)Z",
            at = @At("HEAD"),
            cancellable = true)
    private static void amu$ignoreVanished(
            EntityLiving attacker,
            @Nullable EntityLivingBase target,
            boolean includeInvincibles,
            boolean checkSight,
            CallbackInfoReturnable<Boolean> cir) {
        if (target != null && VanishManager.isVanished(target)) {
            cir.setReturnValue(false);
        }
    }
}
