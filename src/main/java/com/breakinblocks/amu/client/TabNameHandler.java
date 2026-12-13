package com.breakinblocks.amu.client;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.net.UpdateTabNameMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

public final class TabNameHandler {
    private TabNameHandler() {}

    public static void handle(UpdateTabNameMessage message) {
        NetHandlerPlayClient connection = Minecraft.getMinecraft().getConnection();
        if (connection == null) {
            return;
        }
        NetworkPlayerInfo info = connection.getPlayerInfo(message.uuid());
        if (info == null) {
            return;
        }
        ITextComponent component = new TextComponentString("");
        if (message.recording() != PlayerData.RecordingStatus.NONE) {
            ITextComponent marker = new TextComponentString("\u23FA");
            marker.getStyle().setColor(message.recording().color());
            component.appendSibling(marker);
        }
        ITextComponent name =
                new TextComponentString(message.nickname().isEmpty() ? message.name() : message.nickname());
        if (message.afk()) {
            name.getStyle().setColor(TextFormatting.GRAY);
        }
        component.appendSibling(name);
        info.setDisplayName(component);
    }
}
