package com.breakinblocks.amu.fabric.platform;

import com.breakinblocks.amu.platform.TeleportHookService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class FabricTeleportHookService implements TeleportHookService {
    @Override
    public boolean allowTeleport(ServerPlayer player, ServerLevel level, Vec3 target) {
        return true;
    }
}
