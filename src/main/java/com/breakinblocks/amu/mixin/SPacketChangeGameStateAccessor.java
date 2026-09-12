package com.breakinblocks.amu.mixin;

import net.minecraft.network.play.server.SPacketChangeGameState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SPacketChangeGameState.class)
public interface SPacketChangeGameStateAccessor {
    @Accessor("state")
    int amu$state();
}
