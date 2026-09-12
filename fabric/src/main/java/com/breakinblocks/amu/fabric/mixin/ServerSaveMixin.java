package com.breakinblocks.amu.fabric.mixin;

import com.breakinblocks.amu.events.ServerEvents;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
public abstract class ServerSaveMixin {
    @Inject(method = "saveAllChunks", at = @At("HEAD"))
    private void amu$onSave(boolean suppressLog, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir) {
        ServerEvents.onLevelSave((MinecraftServer) (Object) this);
    }
}
