package com.breakinblocks.amu.mixin;

import net.minecraft.network.play.server.S38PacketPlayerListItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(S38PacketPlayerListItem.class)
public interface S38PacketPlayerListItemAccessor {
    @Accessor("field_149126_a")
    String amu$name();

    @Accessor("field_149124_b")
    boolean amu$online();

    @Accessor("field_149125_c")
    int amu$ping();
}
