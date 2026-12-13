package com.breakinblocks.amu.moderation;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.mixin.S38PacketPlayerListItemAccessor;
import com.breakinblocks.amu.social.TabList;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S13PacketDestroyEntities;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class VanishManager {
    private VanishManager() {}

    public static boolean isVanished(UUID uuid) {
        return PlayerDataStore.get(uuid).map(PlayerData::isVanished).orElse(false);
    }

    public static boolean isVanished(Entity entity) {
        return entity instanceof EntityPlayerMP && isVanished(entity.getUniqueID());
    }

    public static boolean canSee(EntityPlayerMP viewer, UUID target) {
        return viewer.getUniqueID().equals(target) || viewer.canCommandSenderUseCommand(2, "") || !isVanished(target);
    }

    public static boolean canSee(EntityPlayerMP viewer, Entity target) {
        return !(target instanceof EntityPlayerMP) || canSee(viewer, target.getUniqueID());
    }

    @Nullable
    public static Packet filterPlayerList(EntityPlayerMP viewer, S38PacketPlayerListItem packet) {
        S38PacketPlayerListItemAccessor info = (S38PacketPlayerListItemAccessor) packet;
        String listName = info.amu$name();
        UUID subject = TabList.uuidForListName(listName);
        if (subject == null) {
            return packet;
        }
        if (info.amu$online() && !canSee(viewer, subject)) {
            return null;
        }
        String shown = TabList.rewrite(listName);
        if (shown == null || shown.equals(listName)) {
            return packet;
        }
        return new S38PacketPlayerListItem(shown, info.amu$online(), info.amu$ping());
    }

    public static void setVanished(EntityPlayerMP player, boolean vanished) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null || data.isVanished() == vanished) {
            return;
        }
        data.setVanished(vanished);
        String shown = TabList.shownName(player);
        IChatComponent fakeMessage = Text.color(
                Translations.translatable(
                        vanished ? "multiplayer.player.left" : "multiplayer.player.joined", player.func_145748_c_()),
                EnumChatFormatting.YELLOW);
        for (EntityPlayerMP viewer : Players.all(player.mcServer)) {
            if (viewer == player || viewer.canCommandSenderUseCommand(2, "")) {
                continue;
            }
            if (vanished) {
                TabList.sendRaw(viewer, new S13PacketDestroyEntities(player.getEntityId()));
                TabList.sendRaw(viewer, new S38PacketPlayerListItem(shown, false, 9999));
            } else {
                TabList.sendRaw(viewer, new S38PacketPlayerListItem(shown, true, player.ping));
            }
            viewer.addChatMessage(fakeMessage.createCopy());
        }
        player.addChatMessage(Text.color(
                Translations.translatable(vanished ? "amu.vanish.enabled" : "amu.vanish.disabled"),
                EnumChatFormatting.GRAY));
    }
}
