package com.breakinblocks.amu.selftest;

import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketChat;
import net.minecraft.network.play.server.SPacketDisconnect;
import net.minecraft.network.play.server.SPacketOpenWindow;
import net.minecraft.network.play.server.SPacketTimeUpdate;
import net.minecraft.util.text.ITextComponent;

final class TestConnection extends NetworkManager {
    final List<String> chat = new ArrayList<>();
    final List<String> windows = new ArrayList<>();
    long lastWorldTime = Long.MIN_VALUE;
    String disconnectReason;

    TestConnection() {
        super(EnumPacketDirection.CLIENTBOUND);
        new EmbeddedChannel(this);
        setConnectionState(EnumConnectionState.PLAY);
    }

    @Override
    public void sendPacket(Packet<?> packet) {
        record(packet);
    }

    @Override
    @SafeVarargs
    public final void sendPacket(
            Packet<?> packet,
            GenericFutureListener<? extends Future<? super Void>> listener,
            GenericFutureListener<? extends Future<? super Void>>... listeners) {
        record(packet);
    }

    @Override
    public void processReceivedPackets() {}

    private void record(Packet<?> packet) {
        try {
            if (packet instanceof SPacketChat) {
                PacketBuffer buf = write(packet);
                ITextComponent component = buf.readTextComponent();
                buf.release();
                chat.add(component.getUnformattedText());
            } else if (packet instanceof SPacketOpenWindow) {
                PacketBuffer buf = write(packet);
                buf.readByte();
                String type = buf.readString(32);
                buf.readTextComponent();
                int slots = buf.readUnsignedByte();
                buf.release();
                windows.add(type + ":" + slots);
            } else if (packet instanceof SPacketTimeUpdate) {
                PacketBuffer buf = write(packet);
                buf.readLong();
                lastWorldTime = buf.readLong();
                buf.release();
            } else if (packet instanceof SPacketDisconnect) {
                PacketBuffer buf = write(packet);
                ITextComponent reason = buf.readTextComponent();
                buf.release();
                disconnectReason = reason.getUnformattedText();
                closeChannel(reason);
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to decode " + packet.getClass().getSimpleName(), e);
        }
    }

    private static PacketBuffer write(Packet<?> packet) throws IOException {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        packet.writePacketData(buf);
        return buf;
    }
}
