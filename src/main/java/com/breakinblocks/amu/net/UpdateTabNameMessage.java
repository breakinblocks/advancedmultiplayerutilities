package com.breakinblocks.amu.net;

import com.breakinblocks.amu.data.PlayerData;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public final class UpdateTabNameMessage implements IMessage {
    private UUID uuid;
    private String name;
    private String nickname;
    private PlayerData.RecordingStatus recording;
    private boolean afk;

    public UpdateTabNameMessage() {}

    public UpdateTabNameMessage(
            UUID uuid, String name, String nickname, PlayerData.RecordingStatus recording, boolean afk) {
        this.uuid = uuid;
        this.name = name;
        this.nickname = nickname;
        this.recording = recording;
        this.afk = afk;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public String nickname() {
        return nickname;
    }

    public PlayerData.RecordingStatus recording() {
        return recording;
    }

    public boolean afk() {
        return afk;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        PacketBuffer buffer = new PacketBuffer(buf);
        uuid = buffer.readUniqueId();
        name = buffer.readString(64);
        nickname = buffer.readString(64);
        recording = PlayerData.RecordingStatus.byOrdinal(buffer.readVarInt());
        afk = buffer.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        PacketBuffer buffer = new PacketBuffer(buf);
        buffer.writeUniqueId(uuid);
        buffer.writeString(name);
        buffer.writeString(nickname);
        buffer.writeVarInt(recording.ordinal());
        buffer.writeBoolean(afk);
    }
}
