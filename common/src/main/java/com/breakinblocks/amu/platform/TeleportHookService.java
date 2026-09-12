package com.breakinblocks.amu.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public interface TeleportHookService {
    boolean allowTeleport(ServerPlayer player, ServerLevel level, Vec3 target);
}
