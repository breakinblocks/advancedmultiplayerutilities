package com.breakinblocks.amu.forge.platform;

import com.breakinblocks.amu.platform.TeleportHookService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityTeleportEvent;

public final class ForgeTeleportHookService implements TeleportHookService {
    @Override
    public boolean allowTeleport(ServerPlayer player, Vec3 target) {
        AMUTeleportEvent event = new AMUTeleportEvent(player, target.x, target.y, target.z);
        MinecraftForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    public static final class AMUTeleportEvent extends EntityTeleportEvent.TeleportCommand {
        public AMUTeleportEvent(Entity entity, double x, double y, double z) {
            super(entity, x, y, z);
        }
    }
}
