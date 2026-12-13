package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;

public final class VanishManager {
    private VanishManager() {}

    public static boolean isVanished(UUID uuid) {
        return PlayerDataStore.get(uuid).map(PlayerData::isVanished).orElse(false);
    }

    public static boolean isVanished(Entity entity) {
        return entity instanceof ServerPlayer player && isVanished(player.getUUID());
    }

    public static boolean canSee(ServerPlayer viewer, UUID target) {
        return viewer.getUUID().equals(target)
                || viewer.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || !isVanished(target);
    }

    public static boolean canSee(ServerPlayer viewer, Entity target) {
        return !(target instanceof ServerPlayer player) || canSee(viewer, player.getUUID());
    }

    public static void setVanished(ServerPlayer player, boolean vanished) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null || data.isVanished() == vanished) {
            return;
        }
        data.setVanished(vanished);
        Component fakeMessage = Translations.translatable(
                        vanished ? "multiplayer.player.left" : "multiplayer.player.joined", player.getDisplayName())
                .withStyle(ChatFormatting.YELLOW);
        for (ServerPlayer viewer : player.level().getServer().getPlayerList().getPlayers()) {
            if (viewer == player || viewer.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                continue;
            }
            if (vanished) {
                viewer.connection.send(new ClientboundRemoveEntitiesPacket(player.getId()));
                viewer.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(player.getUUID())));
            } else {
                viewer.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player)));
            }
            viewer.sendSystemMessage(fakeMessage, false);
        }
        for (ServerPlayer admin : player.level().getServer().getPlayerList().getPlayers()) {
            if (admin.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                admin.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player)));
            }
        }
        player.sendSystemMessage(
                Translations.translatable(vanished ? "amu.vanish.enabled" : "amu.vanish.disabled")
                        .withStyle(ChatFormatting.GRAY),
                false);
    }
}
