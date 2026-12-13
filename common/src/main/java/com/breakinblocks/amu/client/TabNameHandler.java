package com.breakinblocks.amu.client;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class TabNameHandler {
    private TabNameHandler() {}

    public static void handle(UpdateTabNamePayload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return;
        }
        PlayerInfo info = connection.getPlayerInfo(payload.uuid());
        if (info == null) {
            return;
        }
        MutableComponent component = Component.empty();
        if (payload.recording() != PlayerData.RecordingStatus.NONE) {
            component.append(
                    Component.literal("⏺").withStyle(payload.recording().style()));
        }
        MutableComponent name = Component.literal(payload.nickname().isEmpty() ? payload.name() : payload.nickname());
        if (payload.afk()) {
            name.withStyle(ChatFormatting.GRAY);
        }
        component.append(name);
        info.setTabListDisplayName(component);
    }
}
