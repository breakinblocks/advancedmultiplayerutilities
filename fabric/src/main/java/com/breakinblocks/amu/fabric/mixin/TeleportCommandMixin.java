package com.breakinblocks.amu.fabric.mixin;

import com.breakinblocks.amu.events.ServerEvents;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TeleportCommand.class)
public abstract class TeleportCommandMixin {
    @Inject(method = "performTeleport", at = @At("HEAD"))
    private static void amu$recordHistory(
            CommandSourceStack source,
            Entity entity,
            ServerLevel level,
            double x,
            double y,
            double z,
            Set<ClientboundPlayerPositionPacket.RelativeArgument> relative,
            float yaw,
            float pitch,
            @Coerce Object lookAt,
            CallbackInfo ci) {
        if (entity instanceof ServerPlayer player) {
            ServerEvents.onForeignTeleport(player);
        }
    }
}
