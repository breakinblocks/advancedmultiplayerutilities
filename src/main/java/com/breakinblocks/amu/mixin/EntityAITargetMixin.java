package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.moderation.VanishManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(EntityAITarget.class)
public abstract class EntityAITargetMixin {
    @Inject(method = "isSuitableTarget(Lnet/minecraft/entity/EntityLivingBase;Z)Z", at = @At("HEAD"), cancellable = true)
    private void amu$ignoreVanished(@Nullable EntityLivingBase target, boolean includeInvincibles, CallbackInfoReturnable<Boolean> cir) {
        if (target != null && VanishManager.isVanished(target)) {
            cir.setReturnValue(false);
        }
    }
}
