package com.breakinblocks.amu.neoforge.platform;

import com.breakinblocks.amu.platform.TeleportHookService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

public final class NeoForgeTeleportHookService implements TeleportHookService {
    @Override
    public boolean allowTeleport(ServerPlayer player, ServerLevel level, Vec3 target) {
        AMUTeleportEvent event = new AMUTeleportEvent(player, level, target.x, target.y, target.z);
        NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    public static final class AMUTeleportEvent extends EntityTeleportEvent.TeleportCommand {
        public AMUTeleportEvent(Entity entity, ServerLevel level, double x, double y, double z) {
            super(entity, level, x, y, z);
        }
    }
}
