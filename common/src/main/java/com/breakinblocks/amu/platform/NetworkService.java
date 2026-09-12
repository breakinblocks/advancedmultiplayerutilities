package com.breakinblocks.amu.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public interface NetworkService {
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    void sendToAll(MinecraftServer server, CustomPacketPayload payload);
}
