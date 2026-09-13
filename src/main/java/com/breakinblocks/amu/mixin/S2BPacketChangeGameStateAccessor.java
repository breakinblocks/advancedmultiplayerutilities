package com.breakinblocks.amu.mixin;

import net.minecraft.network.play.server.S2BPacketChangeGameState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(S2BPacketChangeGameState.class)
public interface S2BPacketChangeGameStateAccessor {
    @Accessor("field_149140_b")
    int amu$state();
}
