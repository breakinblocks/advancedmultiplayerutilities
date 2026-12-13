package com.breakinblocks.amu.net;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.data.PlayerData;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record UpdateTabNamePayload(
        UUID uuid, String name, String nickname, PlayerData.RecordingStatus recording, boolean afk)
        implements CustomPacketPayload {
    public static final Type<UpdateTabNamePayload> TYPE = new Type<>(AMU.id("update_tab_name"));
    public static final StreamCodec<FriendlyByteBuf, UpdateTabNamePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            UpdateTabNamePayload::uuid,
            ByteBufCodecs.STRING_UTF8,
            UpdateTabNamePayload::name,
            ByteBufCodecs.STRING_UTF8,
            UpdateTabNamePayload::nickname,
            ByteBufCodecs.VAR_INT.map(PlayerData.RecordingStatus::byOrdinal, PlayerData.RecordingStatus::ordinal),
            UpdateTabNamePayload::recording,
            ByteBufCodecs.BOOL,
            UpdateTabNamePayload::afk,
            UpdateTabNamePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
