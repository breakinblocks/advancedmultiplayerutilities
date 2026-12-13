package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.mixin.SPacketPlayerListItemAccessor;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.SPacketDestroyEntities;
import net.minecraft.network.play.server.SPacketPlayerListItem;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

public final class VanishManager {
    private VanishManager() {}

    public static boolean isVanished(UUID uuid) {
        return PlayerDataStore.get(uuid).map(PlayerData::isVanished).orElse(false);
    }

    public static boolean isVanished(Entity entity) {
        return entity instanceof EntityPlayerMP && isVanished(entity.getUniqueID());
    }

    public static boolean canSee(EntityPlayerMP viewer, UUID target) {
        return viewer.getUniqueID().equals(target) || viewer.canUseCommand(2, "") || !isVanished(target);
    }

    public static boolean canSee(EntityPlayerMP viewer, Entity target) {
        return !(target instanceof EntityPlayerMP) || canSee(viewer, target.getUniqueID());
    }

    @Nullable
    public static Packet<?> filterPlayerList(EntityPlayerMP viewer, SPacketPlayerListItem packet) {
        SPacketPlayerListItemAccessor info = (SPacketPlayerListItemAccessor) packet;
        if (info.amu$action() == SPacketPlayerListItem.Action.REMOVE_PLAYER || viewer.canUseCommand(2, "")) {
            return packet;
        }
        boolean hidden = false;
        List<EntityPlayerMP> visible = new ArrayList<>();
        for (SPacketPlayerListItem.AddPlayerData entry : info.amu$players()) {
            if (canSee(viewer, entry.getProfile().getId())) {
                EntityPlayerMP target = viewer.getServer()
                        .getPlayerList()
                        .getPlayerByUUID(entry.getProfile().getId());
                if (target != null) {
                    visible.add(target);
                }
            } else {
                hidden = true;
            }
        }
        if (!hidden) {
            return packet;
        }
        return visible.isEmpty() ? null : new SPacketPlayerListItem(info.amu$action(), visible);
    }

    public static void setVanished(EntityPlayerMP player, boolean vanished) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null || data.isVanished() == vanished) {
            return;
        }
        data.setVanished(vanished);
        ITextComponent fakeMessage = Text.color(
                Translations.translatable(
                        vanished ? "multiplayer.player.left" : "multiplayer.player.joined", player.getDisplayName()),
                TextFormatting.YELLOW);
        for (EntityPlayerMP viewer : player.getServer().getPlayerList().getPlayers()) {
            if (viewer == player || viewer.canUseCommand(2, "")) {
                continue;
            }
            if (vanished) {
                viewer.connection.sendPacket(new SPacketDestroyEntities(player.getEntityId()));
                viewer.connection.sendPacket(
                        new SPacketPlayerListItem(SPacketPlayerListItem.Action.REMOVE_PLAYER, player));
            } else {
                viewer.connection.sendPacket(
                        new SPacketPlayerListItem(SPacketPlayerListItem.Action.ADD_PLAYER, player));
            }
            viewer.sendMessage(fakeMessage.createCopy());
        }
        for (EntityPlayerMP admin : player.getServer().getPlayerList().getPlayers()) {
            if (admin.canUseCommand(2, "")) {
                admin.connection.sendPacket(new SPacketPlayerListItem(SPacketPlayerListItem.Action.ADD_PLAYER, player));
            }
        }
        player.sendMessage(Text.color(
                Translations.translatable(vanished ? "amu.vanish.enabled" : "amu.vanish.disabled"),
                TextFormatting.GRAY));
    }
}
