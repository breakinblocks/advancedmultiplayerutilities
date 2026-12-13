package com.breakinblocks.amu.selftest;

import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.concurrent.GenericFutureListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S03PacketTimeUpdate;
import net.minecraft.network.play.server.S2DPacketOpenWindow;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.util.IChatComponent;

final class TestConnection extends NetworkManager {
    final List<String> chat = new ArrayList<>();
    final List<String> windows = new ArrayList<>();
    final Set<String> tabList = new LinkedHashSet<>();
    long lastWorldTime = Long.MIN_VALUE;
    String disconnectReason;

    TestConnection() {
        super(false);
        new EmbeddedChannel(this);
        setConnectionState(EnumConnectionState.PLAY);
    }

    @Override
    public void scheduleOutboundPacket(Packet packet, GenericFutureListener... listeners) {
        record(packet);
    }

    @Override
    public void processReceivedPackets() {}

    private void record(Packet packet) {
        try {
            if (packet instanceof S02PacketChat) {
                PacketBuffer buf = write(packet);
                IChatComponent component = IChatComponent.Serializer.func_150699_a(buf.readStringFromBuffer(32767));
                buf.release();
                chat.add(component.getUnformattedText());
            } else if (packet instanceof S2DPacketOpenWindow) {
                PacketBuffer buf = write(packet);
                buf.readUnsignedByte();
                int type = buf.readUnsignedByte();
                buf.readStringFromBuffer(32);
                int slots = buf.readUnsignedByte();
                buf.release();
                windows.add(type + ":" + slots);
            } else if (packet instanceof S38PacketPlayerListItem) {
                PacketBuffer buf = write(packet);
                String name = buf.readStringFromBuffer(16);
                boolean online = buf.readBoolean();
                buf.release();
                if (online) {
                    tabList.add(name);
                } else {
                    tabList.remove(name);
                }
            } else if (packet instanceof S03PacketTimeUpdate) {
                PacketBuffer buf = write(packet);
                buf.readLong();
                lastWorldTime = buf.readLong();
                buf.release();
            } else if (packet instanceof S40PacketDisconnect) {
                PacketBuffer buf = write(packet);
                IChatComponent reason = IChatComponent.Serializer.func_150699_a(buf.readStringFromBuffer(32767));
                buf.release();
                disconnectReason = reason.getUnformattedText();
                closeChannel(reason);
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to decode " + packet.getClass().getSimpleName(), e);
        }
    }

    private static PacketBuffer write(Packet packet) throws IOException {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        packet.writePacketData(buf);
        return buf;
    }
}
