package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.commands.CommandPermissions;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerPlayerSuggestionContext.class)
public abstract class ServerPlayerSuggestionContextMixin {
    @Redirect(
            method = "permissions",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;permissions()Lnet/minecraft/server/permissions/PermissionSet;"))
    private PermissionSet amu$playerPermissions(ServerPlayer player) {
        return CommandPermissions.forCommands(
                player.permissions(), player.level().getServer(), player);
    }
}
