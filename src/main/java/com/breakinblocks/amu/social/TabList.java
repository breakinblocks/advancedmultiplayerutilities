package com.breakinblocks.amu.social;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.util.Players;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class TabList {
    private static final Map<UUID, String> SHOWN = new HashMap<>();
    private static final Map<String, UUID> BY_NAME = new HashMap<>();

    private TabList() {}

    public static String tabName(EntityPlayerMP player) {
        PlayerData data = PlayerDataStore.get(player.getUniqueID()).orElse(null);
        if (data == null) {
            return player.getCommandSenderName();
        }
        StringBuilder name = new StringBuilder();
        if (data.recording() != PlayerData.RecordingStatus.NONE
                && data.recording().color() != null) {
            name.append(data.recording().color()).append('●').append(EnumChatFormatting.RESET);
        }
        if (data.isAfk()) {
            name.append(EnumChatFormatting.GRAY);
        }
        name.append(data.nick().isEmpty() ? player.getCommandSenderName() : data.nick());
        return clamp(name.toString());
    }

    private static String clamp(String name) {
        if (name.length() <= 16) {
            return name;
        }
        int end = name.charAt(15) == '§' ? 15 : 16;
        return name.substring(0, end);
    }

    public static void register(EntityPlayerMP player) {
        BY_NAME.put(player.getCommandSenderName(), player.getUniqueID());
        SHOWN.put(player.getUniqueID(), tabName(player));
    }

    public static String shownName(EntityPlayerMP player) {
        String shown = SHOWN.get(player.getUniqueID());
        if (shown == null) {
            register(player);
            shown = SHOWN.get(player.getUniqueID());
        }
        return shown;
    }

    @Nullable
    public static UUID uuidForListName(String listName) {
        return BY_NAME.get(listName);
    }

    @Nullable
    public static String rewrite(String listName) {
        UUID uuid = BY_NAME.get(listName);
        return uuid == null ? null : SHOWN.get(uuid);
    }

    public static void update(MinecraftServer server, UUID uuid) {
        EntityPlayerMP player = Players.byUuid(server, uuid);
        if (player == null) {
            return;
        }
        String previous = shownName(player);
        String current = tabName(player);
        if (current.equals(previous)) {
            return;
        }
        SHOWN.put(uuid, current);
        for (EntityPlayerMP viewer : Players.all(server)) {
            if (!VanishManager.canSee(viewer, uuid)) {
                continue;
            }
            sendRaw(viewer, new S38PacketPlayerListItem(previous, false, 9999));
            sendRaw(viewer, new S38PacketPlayerListItem(current, true, player.ping));
        }
    }

    public static void sendRaw(EntityPlayerMP viewer, Packet packet) {
        viewer.playerNetServerHandler.func_147362_b().scheduleOutboundPacket(packet);
    }

    public static void clear() {
        SHOWN.clear();
        BY_NAME.clear();
    }
}
