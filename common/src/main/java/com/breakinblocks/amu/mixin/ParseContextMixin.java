package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.commands.CommandPermissions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ParseContext.class)
public interface ParseContextMixin {
    @Redirect(
            method = "of(Lnet/minecraft/commands/CommandSourceStack;)Lnet/minecraft/commands/ParseContext;",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/commands/CommandSourceStack;permissions()Lnet/minecraft/server/permissions/PermissionSet;"))
    private static PermissionSet amu$sourcePermissions(CommandSourceStack source) {
        return CommandPermissions.forCommands(source.permissions(), source.getServer(), source.getPlayer());
    }

    @Redirect(
            method = "of(Lnet/minecraft/server/level/ServerPlayer;)Lnet/minecraft/commands/ParseContext;",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;permissions()Lnet/minecraft/server/permissions/PermissionSet;"))
    private static PermissionSet amu$playerPermissions(ServerPlayer player) {
        return CommandPermissions.forCommands(
                player.permissions(), player.level().getServer(), player);
    }
}
