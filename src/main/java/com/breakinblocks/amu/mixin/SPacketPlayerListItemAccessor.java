package com.breakinblocks.amu.mixin;

import net.minecraft.network.play.server.SPacketPlayerListItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(SPacketPlayerListItem.class)
public interface SPacketPlayerListItemAccessor {
    @Accessor("action")
    SPacketPlayerListItem.Action amu$action();

    @Accessor("players")
    List<SPacketPlayerListItem.AddPlayerData> amu$players();
}
