package com.breakinblocks.amu.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public interface TeleportHookService {
    boolean allowTeleport(ServerPlayer player, Vec3 target);
}
