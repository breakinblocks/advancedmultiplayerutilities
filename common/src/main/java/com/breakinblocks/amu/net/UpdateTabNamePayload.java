package com.breakinblocks.amu.net;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.data.PlayerData;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record UpdateTabNamePayload(
        UUID uuid, String name, String nickname, PlayerData.RecordingStatus recording, boolean afk) {
    public static final ResourceLocation ID = AMU.id("update_tab_name");

    public static void write(UpdateTabNamePayload payload, FriendlyByteBuf buf) {
        buf.writeUUID(payload.uuid());
        buf.writeUtf(payload.name());
        buf.writeUtf(payload.nickname());
        buf.writeVarInt(payload.recording().ordinal());
        buf.writeBoolean(payload.afk());
    }

    public static UpdateTabNamePayload read(FriendlyByteBuf buf) {
        return new UpdateTabNamePayload(
                buf.readUUID(),
                buf.readUtf(),
                buf.readUtf(),
                PlayerData.RecordingStatus.byOrdinal(buf.readVarInt()),
                buf.readBoolean());
    }
}
