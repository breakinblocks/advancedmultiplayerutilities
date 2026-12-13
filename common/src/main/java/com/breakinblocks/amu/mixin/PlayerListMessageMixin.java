package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.moderation.VanishManager;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMessageMixin {
    private static final Set<String> AMU_JOIN_QUIT_KEYS =
            Set.of("multiplayer.player.joined", "multiplayer.player.joined.renamed", "multiplayer.player.left");

    @Unique
    private ServerPlayer amu$joiningPlayer;

    @Inject(
            method = "placeNewPlayer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/players/PlayerList;sendPlayerPermissionLevel(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void amu$loadJoiningPlayer(
            Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        PlayerDataStore.getOrCreate(player);
        amu$joiningPlayer = player;
    }

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void amu$clearJoiningPlayer(
            Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        amu$joiningPlayer = null;
    }

    @Shadow
    @Final
    private List<ServerPlayer> players;

    @Inject(
            method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Ljava/util/function/Function;Z)V",
            at = @At("HEAD"),
            cancellable = true)
    private void amu$hideVanishedJoinQuit(
            Component message, Function<ServerPlayer, Component> perPlayer, boolean overlay, CallbackInfo ci) {
        if (!(message.getContents() instanceof TranslatableContents contents)
                || !AMU_JOIN_QUIT_KEYS.contains(contents.getKey())) {
            return;
        }
        Object[] args = contents.getArgs();
        if (args.length == 0 || !(args[0] instanceof Component nameComponent)) {
            return;
        }
        String shown = nameComponent.getString();
        ServerPlayer vanished = null;
        if (!contents.getKey().equals("multiplayer.player.left")
                && amu$joiningPlayer != null
                && amu$joiningPlayer.getDisplayName().getString().equals(shown)
                && VanishManager.isVanished(amu$joiningPlayer.getUUID())) {
            vanished = amu$joiningPlayer;
        }
        for (ServerPlayer player : players) {
            if (VanishManager.isVanished(player.getUUID())
                    && player.getDisplayName().getString().equals(shown)) {
                vanished = player;
                break;
            }
        }
        if (vanished == null) {
            return;
        }
        ci.cancel();
        for (ServerPlayer player : players) {
            if (player == vanished || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                Component personal = perPlayer.apply(player);
                if (personal != null) {
                    player.sendSystemMessage(personal, overlay);
                }
            }
        }
    }
}
